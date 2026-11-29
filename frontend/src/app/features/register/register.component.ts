import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { CoachService } from '../../core/services/coach.service';
import { errorMessage, ToastService } from '../../core/services/toast.service';
import { RegisterAttempt, RegisterCode, RegisterToday } from '../../core/models/models';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { IconComponent } from '../../shared/components/icon.component';
import { RegisterBadgeComponent } from '../../shared/components/register-badge.component';
import { ScoreRingComponent } from '../../shared/components/score-ring.component';

@Component({
  selector: 'app-register',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, PageHeaderComponent, IconComponent, RegisterBadgeComponent, ScoreRingComponent],
  templateUrl: './register.component.html',
  styleUrl: './register.component.scss',
})
export class RegisterComponent {
  private readonly coach = inject(CoachService);
  private readonly toast = inject(ToastService);

  protected readonly data = signal<RegisterToday | null>(null);
  protected readonly loading = signal(true);
  protected readonly submitting = signal(false);
  protected readonly selectedRegister = signal<RegisterCode>('NEUTRE');
  protected readonly text = signal('');
  protected readonly selectedAttemptId = signal<number | null>(null);

  protected readonly wordCount = computed(() => countWords(this.text()));

  protected readonly selectedAttempt = computed<RegisterAttempt | null>(() => {
    const attempts = this.data()?.attempts ?? [];
    if (!attempts.length) return null;
    const id = this.selectedAttemptId();
    return attempts.find((attempt) => attempt.id === id) ?? attempts[attempts.length - 1];
  });

  protected readonly options = computed(() => this.data()?.exercise.options ?? []);

  protected readonly canSubmit = computed(() => this.wordCount() >= 10 && !this.submitting());

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    try {
      const data = await this.coach.first(this.coach.registerToday());
      this.data.set(data);
      this.selectedAttemptId.set(data.attempts.length ? data.attempts[data.attempts.length - 1].id : null);
      const missing = data.exercise.options.find((option) => !data.completedRegisters.includes(option.code));
      if (missing) {
        this.selectedRegister.set(missing.code);
      }
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  protected pick(register: RegisterCode): void {
    if (this.submitting()) return;
    this.selectedRegister.set(register);
  }

  protected onInput(event: Event): void {
    this.text.set((event.target as HTMLTextAreaElement).value);
  }

  protected isDone(code: RegisterCode): boolean {
    return (this.data()?.completedRegisters ?? []).includes(code);
  }

  protected select(attempt: RegisterAttempt): void {
    this.selectedAttemptId.set(attempt.id);
  }

  protected timeOf(attempt: RegisterAttempt): string {
    return new Date(attempt.createdAt).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
  }

  protected scoreTone(score: number): 'green' | 'gold' | 'rouge' {
    if (score >= 75) return 'green';
    if (score >= 55) return 'gold';
    return 'rouge';
  }

  protected async submit(): Promise<void> {
    const text = this.text().trim();
    if (!text || this.submitting()) return;
    this.submitting.set(true);
    try {
      const data = await this.coach.first(this.coach.submitRegister(this.selectedRegister(), text));
      this.data.set(data);
      const last = data.attempts[data.attempts.length - 1];
      this.selectedAttemptId.set(last?.id ?? null);
      this.text.set('');
      this.toast.success(`Version ${this.labelOf(this.selectedRegister())} corrigée : ${last?.feedback.score ?? 0}/100.`);
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.submitting.set(false);
    }
  }

  protected labelOf(code: RegisterCode): string {
    const labels: Record<RegisterCode, string> = { ARGOT: 'argot', NEUTRE: 'neutre', SOUTENU: 'soutenu' };
    return labels[code];
  }
}

function countWords(text: string): number {
  const trimmed = text.trim();
  if (!trimmed) return 0;
  return trimmed.split(/\s+/).length;
}
