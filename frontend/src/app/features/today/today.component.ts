import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { CoachService } from '../../core/services/coach.service';
import { TodayStore } from '../../core/services/today.store';
import { errorMessage, ToastService } from '../../core/services/toast.service';
import { ProgressItem } from '../../core/models/models';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { IconComponent } from '../../shared/components/icon.component';
import { ScoreRingComponent } from '../../shared/components/score-ring.component';

@Component({
  selector: 'app-today',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, RouterLink, PageHeaderComponent, IconComponent, ScoreRingComponent],
  templateUrl: './today.component.html',
  styleUrl: './today.component.scss',
})
export class TodayComponent {
  private readonly coach = inject(CoachService);
  private readonly store = inject(TodayStore);
  private readonly toast = inject(ToastService);

  protected readonly data = this.store.data;
  protected readonly loading = computed(() => this.store.loading() && this.data() === null);
  protected readonly regenerating = signal(false);
  protected readonly confirmRegenerate = signal(false);

  protected readonly greeting = computed(() => {
    const hour = new Date().getHours();
    if (hour < 12) return 'Bonjour';
    if (hour < 18) return 'Bon après-midi';
    return 'Bonsoir';
  });

  protected readonly percent = computed(() => {
    const today = this.data();
    if (!today || today.total === 0) return 0;
    return Math.round((today.completed * 100) / today.total);
  });

  protected readonly nextItem = computed<ProgressItem | null>(() => {
    const today = this.data();
    if (!today) return null;
    return today.progress.find((item) => !item.done) ?? today.progress[0] ?? null;
  });

  protected readonly moduleIcons: Record<string, string> = {
    fluency: 'mic',
    chat: 'chat',
    writing: 'pen',
    chunks: 'layers',
    register: 'shuffle',
    anki: 'cards',
  };

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    try {
      await this.store.refresh();
    } catch (error) {
      this.toast.error(errorMessage(error));
    }
  }

  protected async regenerate(): Promise<void> {
    if (!this.confirmRegenerate()) {
      this.confirmRegenerate.set(true);
      setTimeout(() => this.confirmRegenerate.set(false), 4000);
      return;
    }
    this.confirmRegenerate.set(false);
    this.regenerating.set(true);
    try {
      await this.coach.first(this.coach.regenerateTheme());
      this.toast.success('Nouveau thème généré pour cette semaine.');
      await this.load();
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.regenerating.set(false);
    }
  }

  protected moduleIcon(key: string): string {
    return this.moduleIcons[key] ?? 'spark';
  }
}
