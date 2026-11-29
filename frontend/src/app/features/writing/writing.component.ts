import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { CoachService } from '../../core/services/coach.service';
import { errorMessage, ToastService } from '../../core/services/toast.service';
import { WritingSubmission, WritingToday } from '../../core/models/models';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { IconComponent } from '../../shared/components/icon.component';
import { ScoreRingComponent } from '../../shared/components/score-ring.component';

@Component({
  selector: 'app-writing',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, PageHeaderComponent, IconComponent, ScoreRingComponent],
  templateUrl: './writing.component.html',
  styleUrl: './writing.component.scss',
})
export class WritingComponent {
  private readonly coach = inject(CoachService);
  private readonly toast = inject(ToastService);

  protected readonly data = signal<WritingToday | null>(null);
  protected readonly loading = signal(true);
  protected readonly submitting = signal(false);
  protected readonly text = signal('');
  protected readonly selectedSubmissionId = signal<number | null>(null);

  protected readonly wordCount = computed(() => countWords(this.text()));

  protected readonly selectedSubmission = computed<WritingSubmission | null>(() => {
    const submissions = this.data()?.submissions ?? [];
    if (!submissions.length) return null;
    const id = this.selectedSubmissionId();
    return submissions.find((submission) => submission.id === id) ?? submissions[submissions.length - 1];
  });

  protected readonly targetLabel = computed(() => {
    const prompt = this.data()?.prompt;
    if (!prompt) return '';
    return `${prompt.minWords}–${prompt.maxWords} mots`;
  });

  protected readonly inRange = computed(() => {
    const prompt = this.data()?.prompt;
    if (!prompt) return false;
    const words = this.wordCount();
    return words >= prompt.minWords && words <= prompt.maxWords;
  });

  protected readonly progressPercent = computed(() => {
    const prompt = this.data()?.prompt;
    if (!prompt || prompt.maxWords === 0) return 0;
    return Math.min(100, Math.round((this.wordCount() / prompt.maxWords) * 100));
  });

  protected readonly canSubmit = computed(() => this.wordCount() >= 20 && !this.submitting());

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    try {
      const data = await this.coach.first(this.coach.writingToday());
      this.data.set(data);
      this.selectedSubmissionId.set(data.submissions.length ? data.submissions[data.submissions.length - 1].id : null);
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  protected onInput(event: Event): void {
    this.text.set((event.target as HTMLTextAreaElement).value);
  }

  protected async submit(): Promise<void> {
    const text = this.text().trim();
    if (!text || this.submitting()) return;
    this.submitting.set(true);
    try {
      const data = await this.coach.first(this.coach.submitWriting(text));
      this.data.set(data);
      const last = data.submissions[data.submissions.length - 1];
      this.selectedSubmissionId.set(last?.id ?? null);
      this.text.set('');
      this.toast.success(`Texte corrigé : ${last?.feedback.score ?? 0}/100.`);
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.submitting.set(false);
    }
  }

  protected select(submission: WritingSubmission): void {
    this.selectedSubmissionId.set(submission.id);
  }

  protected timeOf(submission: WritingSubmission): string {
    return new Date(submission.createdAt).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
  }

  protected scoreTone(score: number): 'green' | 'gold' | 'rouge' {
    if (score >= 75) return 'green';
    if (score >= 55) return 'gold';
    return 'rouge';
  }
}

function countWords(text: string): number {
  const trimmed = text.trim();
  if (!trimmed) return 0;
  return trimmed.split(/\s+/).length;
}
