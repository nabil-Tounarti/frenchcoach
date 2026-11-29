import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { CoachService } from '../../core/services/coach.service';
import { errorMessage, ToastService } from '../../core/services/toast.service';
import { FluencyAttempt, FluencyRound, FluencyToday } from '../../core/models/models';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'app-fluency',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, PageHeaderComponent, IconComponent],
  templateUrl: './fluency.component.html',
  styleUrl: './fluency.component.scss',
})
export class FluencyComponent {
  private readonly coach = inject(CoachService);
  private readonly toast = inject(ToastService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly data = signal<FluencyToday | null>(null);
  protected readonly loading = signal(true);
  protected readonly submitting = signal(false);
  protected readonly hideText = signal(false);

  protected readonly selectedRound = signal(1);
  protected readonly remaining = signal(240);
  protected readonly elapsed = signal(0);
  protected readonly running = signal(false);
  protected readonly spokenWords = signal<number | null>(null);

  private timer: ReturnType<typeof setInterval> | null = null;

  protected readonly currentRound = computed<FluencyRound | null>(() => {
    const rounds = this.data()?.rounds ?? [];
    return rounds.find((round) => round.round === this.selectedRound()) ?? rounds[0] ?? null;
  });

  protected readonly paragraphs = computed(() => {
    const text = this.data()?.text ?? '';
    return text
      .split(/\n\s*\n/)
      .map((paragraph) => paragraph.replace(/\s+/g, ' ').trim())
      .filter(Boolean);
  });

  protected readonly readingMinutes = computed(() => {
    const words = this.data()?.wordCount ?? 0;
    return Math.max(1, Math.round(words / 190));
  });

  protected readonly timeLabel = computed(() => {
    const total = Math.max(0, this.remaining());
    const minutes = Math.floor(total / 60);
    const seconds = total % 60;
    return `${minutes}:${seconds.toString().padStart(2, '0')}`;
  });

  protected readonly timerPercent = computed(() => {
    const round = this.currentRound();
    if (!round) return 0;
    return Math.min(100, Math.round((this.elapsed() / round.seconds) * 100));
  });

  protected readonly circumference = 2 * Math.PI * 88;
  protected readonly dashOffset = computed(() => this.circumference * (1 - this.timerPercent() / 100));

  protected readonly attemptedRounds = computed(() => {
    const set = new Set<number>();
    for (const attempt of this.data()?.attempts ?? []) {
      set.add(attempt.round);
    }
    return set;
  });

  protected readonly estimatedWpm = computed(() => {
    const words = this.spokenWords() ?? 0;
    const duration = this.effectiveDuration();
    if (!words || duration <= 0) return 0;
    return Math.round(words / (duration / 60));
  });

  protected readonly canSubmit = computed(() => (this.spokenWords() ?? 0) > 0 && !this.submitting());

  constructor() {
    void this.load();
    this.destroyRef.onDestroy(() => this.clearTimer());
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    try {
      const data = await this.coach.first(this.coach.fluencyToday());
      this.data.set(data);
      this.resetTimer();
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  protected selectRound(round: FluencyRound): void {
    if (this.running()) return;
    this.selectedRound.set(round.round);
    this.resetTimer();
  }

  protected toggleTimer(): void {
    if (this.running()) {
      this.pauseTimer();
      return;
    }
    if (this.remaining() <= 0) {
      this.resetTimer();
    }
    this.running.set(true);
    this.timer = setInterval(() => {
      this.remaining.update((value) => Math.max(0, value - 1));
      this.elapsed.update((value) => value + 1);
      if (this.remaining() <= 0) {
        this.pauseTimer();
        this.toast.info('Temps écoulé. Note le nombre de mots que tu as prononcés.');
      }
    }, 1000);
  }

  protected resetTimer(): void {
    this.clearTimer();
    this.running.set(false);
    this.elapsed.set(0);
    this.remaining.set(this.currentRound()?.seconds ?? 240);
  }

  protected onWordsInput(event: Event): void {
    const value = Number((event.target as HTMLInputElement).value);
    this.spokenWords.set(Number.isFinite(value) && value > 0 ? value : null);
  }

  protected async submit(): Promise<void> {
    const words = this.spokenWords() ?? 0;
    if (words <= 0) {
      this.toast.error('Indique combien de mots tu as prononcés.');
      return;
    }
    this.submitting.set(true);
    try {
      const data = await this.coach.first(
        this.coach.submitFluency({
          round: this.selectedRound(),
          durationSeconds: this.effectiveDuration(),
          wordCountSpoken: words,
        }),
      );
      this.data.set(data);
      const last = data.attempts[data.attempts.length - 1];
      this.toast.success(`Passage enregistré : ${last?.wpm ?? 0} mots/minute.`);
      this.spokenWords.set(null);
      this.resetTimer();
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.submitting.set(false);
    }
  }

  protected bestOf(attempt: FluencyAttempt): string {
    return new Date(attempt.createdAt).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
  }

  private effectiveDuration(): number {
    if (this.elapsed() > 0) {
      return this.elapsed();
    }
    return this.currentRound()?.seconds ?? 0;
  }

  private pauseTimer(): void {
    this.clearTimer();
    this.running.set(false);
  }

  private clearTimer(): void {
    if (this.timer) {
      clearInterval(this.timer);
      this.timer = null;
    }
  }
}
