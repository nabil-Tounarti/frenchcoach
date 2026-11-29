import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { CoachService } from '../../core/services/coach.service';
import { errorMessage, ToastService } from '../../core/services/toast.service';
import { Chunk, ChunksToday, RegisterCode } from '../../core/models/models';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { IconComponent } from '../../shared/components/icon.component';
import { RegisterBadgeComponent } from '../../shared/components/register-badge.component';

type Filter = 'ALL' | RegisterCode;

@Component({
  selector: 'app-chunks',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, PageHeaderComponent, IconComponent, RegisterBadgeComponent],
  templateUrl: './chunks.component.html',
  styleUrl: './chunks.component.scss',
})
export class ChunksComponent {
  private readonly coach = inject(CoachService);
  private readonly toast = inject(ToastService);

  protected readonly data = signal<ChunksToday | null>(null);
  protected readonly loading = signal(true);
  protected readonly filter = signal<Filter>('ALL');
  protected readonly pending = signal<Set<number>>(new Set());
  protected readonly added = signal<Set<number>>(new Set());

  protected readonly filters: { code: Filter; label: string }[] = [
    { code: 'ALL', label: 'Tous' },
    { code: 'ARGOT', label: 'Argot' },
    { code: 'NEUTRE', label: 'Neutre' },
    { code: 'SOUTENU', label: 'Soutenu' },
  ];

  protected readonly chunks = computed<Chunk[]>(() => {
    const all = this.data()?.chunks ?? [];
    const filter = this.filter();
    return filter === 'ALL' ? all : all.filter((chunk) => chunk.register === filter);
  });

  protected readonly counts = computed(() => {
    const all = this.data()?.chunks ?? [];
    return {
      total: all.length,
      argot: all.filter((chunk) => chunk.register === 'ARGOT').length,
      neutre: all.filter((chunk) => chunk.register === 'NEUTRE').length,
      soutenu: all.filter((chunk) => chunk.register === 'SOUTENU').length,
    };
  });

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    try {
      const data = await this.coach.first(this.coach.chunksToday());
      this.data.set(data);
      const saved = new Set<number>();
      for (const chunk of data.chunks) {
        if (chunk.addedToAnki) saved.add(chunk.index);
      }
      this.added.set(saved);
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  protected setFilter(code: Filter): void {
    this.filter.set(code);
  }

  protected isAdded(chunk: Chunk): boolean {
    return chunk.addedToAnki || this.added().has(chunk.index);
  }

  protected isPending(chunk: Chunk): boolean {
    return this.pending().has(chunk.index);
  }

  protected async addToAnki(chunk: Chunk): Promise<void> {
    if (this.isAdded(chunk) || this.isPending(chunk)) return;
    this.pending.update((set) => new Set(set).add(chunk.index));
    try {
      const response = await this.coach.first(this.coach.addChunkToAnki(chunk.index));
      this.added.update((set) => new Set(set).add(chunk.index));
      const current = this.data();
      if (current) {
        this.data.set({
          ...current,
          chunks: current.chunks.map((item) =>
            item.index === chunk.index ? { ...item, addedToAnki: true } : item,
          ),
        });
      }
      this.toast.success(response.created ? 'Chunk ajouté à Anki.' : 'Ce chunk était déjà dans Anki.');
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.pending.update((set) => {
        const next = new Set(set);
        next.delete(chunk.index);
        return next;
      });
    }
  }

  protected copy(chunk: Chunk): void {
    const text = `${chunk.text}\n\n${chunk.meaning}\n\n${chunk.example}`;
    if (navigator.clipboard) {
      void navigator.clipboard.writeText(text).then(
        () => this.toast.success('Chunk copié.'),
        () => this.toast.error('Impossible de copier dans le presse-papiers.'),
      );
    }
  }
}
