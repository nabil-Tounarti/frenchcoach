import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { CoachService } from '../../core/services/coach.service';
import { errorMessage, ToastService } from '../../core/services/toast.service';
import { AnkiCard, AnkiStats, ErrorEntry } from '../../core/models/models';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { IconComponent } from '../../shared/components/icon.component';

type Tab = 'review' | 'inbox' | 'library';

interface Grade {
  quality: number;
  label: string;
  hint: string;
  tone: string;
}

@Component({
  selector: 'app-anki',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, PageHeaderComponent, IconComponent],
  templateUrl: './anki.component.html',
  styleUrl: './anki.component.scss',
  host: {
    '(document:keydown.space)': 'onSpace($event)',
  },
})
export class AnkiComponent {
  private readonly coach = inject(CoachService);
  private readonly toast = inject(ToastService);

  protected readonly tab = signal<Tab>('review');
  protected readonly loading = signal(true);
  protected readonly busy = signal(false);

  protected readonly stats = signal<AnkiStats>({ total: 0, due: 0, reviewedToday: 0, newToday: 0, retentionRate: 0 });
  protected readonly queue = signal<AnkiCard[]>([]);
  protected readonly reviewedCount = signal(0);
  protected readonly revealed = signal(false);
  protected readonly library = signal<AnkiCard[]>([]);
  protected readonly libraryLoading = signal(false);
  protected readonly inbox = signal<ErrorEntry[]>([]);
  protected readonly inboxLoading = signal(false);

  protected readonly search = signal('');
  protected readonly sourceFilter = signal('');
  protected readonly dueOnly = signal(false);

  protected readonly createOpen = signal(false);
  protected readonly draftFront = signal('');
  protected readonly draftBack = signal('');
  protected readonly draftExplanation = signal('');
  protected readonly draftExample = signal('');
  protected readonly draftSynonyms = signal('');
  protected readonly draftTags = signal('');
  protected readonly creating = signal(false);
  protected readonly confirmDelete = signal<number | null>(null);

  protected readonly grades: Grade[] = [
    { quality: 0, label: 'Oublié', hint: 'à revoir', tone: 'rouge' },
    { quality: 2, label: 'Difficile', hint: 'fragile', tone: 'gold' },
    { quality: 3, label: 'Moyen', hint: 'hésitant', tone: 'gold' },
    { quality: 4, label: 'Bien', hint: 'acquis', tone: 'bleu' },
    { quality: 5, label: 'Facile', hint: 'maîtrisé', tone: 'green' },
  ];

  protected readonly sources = ['', 'THEME', 'FLUENCY', 'CHAT', 'WRITING', 'CHUNKS', 'REGISTER', 'MANUAL'];

  protected readonly currentCard = computed<AnkiCard | null>(() => this.queue()[0] ?? null);
  protected readonly remaining = computed(() => this.queue().length);
  protected readonly done = computed(() => this.queue().length === 0 && !this.loading());
  protected readonly totalToday = computed(() => this.stats().due + this.reviewedCount());

  protected readonly filteredLibrary = computed(() => {
    const needle = this.search().trim().toLowerCase();
    const source = this.sourceFilter();
    return this.library().filter((card) => {
      if (source && card.source !== source) return false;
      if (!needle) return true;
      return [card.front, card.back, card.explanation ?? '', card.example ?? '', card.synonyms.join(' '), card.tags.join(' ')]
        .join(' ')
        .toLowerCase()
        .includes(needle);
    });
  });

  protected readonly pendingInbox = computed(() => this.inbox().length);

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    try {
      const today = await this.coach.first(this.coach.ankiToday());
      this.stats.set(today.stats);
      this.queue.set(today.dueCards);
      this.reviewedCount.set(0);
      this.revealed.set(false);
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
    await Promise.all([this.loadLibrary(), this.loadInbox()]);
  }

  protected async loadInbox(): Promise<void> {
    this.inboxLoading.set(true);
    try {
      this.inbox.set(await this.coach.first(this.coach.ankiInbox()));
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.inboxLoading.set(false);
    }
  }

  protected async loadLibrary(): Promise<void> {
    this.libraryLoading.set(true);
    try {
      const cards = await this.coach.first(
        this.coach.ankiCards({
          q: this.search().trim() || undefined,
          source: this.sourceFilter() || undefined,
          dueOnly: this.dueOnly(),
        }),
      );
      this.library.set(cards);
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.libraryLoading.set(false);
    }
  }

  protected setTab(tab: Tab): void {
    this.tab.set(tab);
    if (tab === 'library' && this.library().length === 0) {
      void this.loadLibrary();
    }
    if (tab === 'inbox') {
      void this.loadInbox();
    }
  }

  protected async addInboxEntry(entry: ErrorEntry): Promise<void> {
    if (this.busy()) return;
    this.busy.set(true);
    try {
      const response = await this.coach.first(this.coach.addFromInbox(entry.id));
      this.inbox.update((entries) => entries.filter((item) => item.id !== entry.id));
      this.library.update((cards) => [response.card, ...cards.filter((card) => card.id !== response.card.id)]);
      this.stats.update((stats) => ({ ...stats, total: stats.total + 1, newToday: stats.newToday + 1 }));
      this.toast.success(`Carte complète créée : ${response.card.front}`);
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }

  protected async dismissInboxEntry(entry: ErrorEntry): Promise<void> {
    try {
      await this.coach.first(this.coach.dismissInboxEntry(entry.id));
      this.inbox.update((entries) => entries.filter((item) => item.id !== entry.id));
      this.toast.info('Erreur écartée.');
    } catch (error) {
      this.toast.error(errorMessage(error));
    }
  }

  protected reveal(): void {
    this.revealed.set(true);
  }

  protected onSpace(event: Event): void {
    const keyboard = event as KeyboardEvent;
    const target = keyboard.target as HTMLElement | null;
    const tag = target?.tagName?.toLowerCase();
    if (tag === 'input' || tag === 'textarea' || tag === 'select' || target?.isContentEditable) {
      return;
    }
    if (this.tab() !== 'review' || this.revealed() || !this.currentCard()) {
      return;
    }
    keyboard.preventDefault();
    this.reveal();
  }

  protected async rate(quality: number): Promise<void> {
    const card = this.currentCard();
    if (!card || this.busy()) return;
    this.busy.set(true);
    try {
      const response = await this.coach.first(this.coach.reviewCard(card.id, quality));
      this.stats.set(response.stats);
      this.reviewedCount.update((count) => count + 1);
      this.queue.update((queue) => queue.slice(1));
      this.revealed.set(false);
      this.library.update((cards) => cards.map((item) => (item.id === response.card.id ? response.card : item)));
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }

  protected onSearch(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
  }

  protected onSource(event: Event): void {
    this.sourceFilter.set((event.target as HTMLSelectElement).value);
    void this.loadLibrary();
  }

  protected toggleDueOnly(): void {
    this.dueOnly.update((value) => !value);
    void this.loadLibrary();
  }

  protected clearFilters(): void {
    this.search.set('');
    this.sourceFilter.set('');
    this.dueOnly.set(false);
    void this.loadLibrary();
  }

  protected toggleCreate(): void {
    this.createOpen.update((open) => !open);
  }

  protected async create(): Promise<void> {
    const front = this.draftFront().trim();
    const back = this.draftBack().trim();
    if (!front || !back) {
      this.toast.error('Le recto et le verso sont obligatoires.');
      return;
    }
    this.creating.set(true);
    try {
      const tags = this.draftTags()
        .split(',')
        .map((tag) => tag.trim())
        .filter(Boolean);
      const synonyms = this.draftSynonyms()
        .split(',')
        .map((synonym) => synonym.trim())
        .filter(Boolean);
      const card = await this.coach.first(
        this.coach.createCard({
          front,
          back,
          explanation: this.draftExplanation().trim() || undefined,
          example: this.draftExample().trim() || undefined,
          synonyms,
          tags,
        }),
      );
      this.library.update((cards) => [card, ...cards]);
      this.stats.update((stats) => ({ ...stats, total: stats.total + 1, newToday: stats.newToday + 1 }));
      this.draftFront.set('');
      this.draftBack.set('');
      this.draftExplanation.set('');
      this.draftExample.set('');
      this.draftSynonyms.set('');
      this.draftTags.set('');
      this.createOpen.set(false);
      this.toast.success('Carte créée.');
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.creating.set(false);
    }
  }

  protected async remove(card: AnkiCard): Promise<void> {
    if (this.confirmDelete() !== card.id) {
      this.confirmDelete.set(card.id);
      setTimeout(() => {
        if (this.confirmDelete() === card.id) this.confirmDelete.set(null);
      }, 3500);
      return;
    }
    this.confirmDelete.set(null);
    try {
      await this.coach.first(this.coach.deleteCard(card.id));
      this.library.update((cards) => cards.filter((item) => item.id !== card.id));
      this.stats.update((stats) => ({ ...stats, total: Math.max(0, stats.total - 1) }));
      this.toast.success('Carte supprimée.');
    } catch (error) {
      this.toast.error(errorMessage(error));
    }
  }

  protected sourceLabel(source: string): string {
    const labels: Record<string, string> = {
      THEME: 'Thème',
      ERROR: 'Erreur',
      FLUENCY: 'Fluence',
      CHAT: 'Chat',
      WRITING: 'Écriture',
      CHUNKS: 'Chunks',
      REGISTER: 'Registres',
      ANKI: 'Anki',
      MANUAL: 'Manuel',
    };
    return labels[source] ?? source;
  }

  protected dueLabel(card: AnkiCard): string {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const due = new Date(card.dueDate + 'T00:00:00');
    const diff = Math.round((due.getTime() - today.getTime()) / 86_400_000);
    if (diff <= 0) return "aujourd'hui";
    if (diff === 1) return 'demain';
    return `dans ${diff} j`;
  }

  protected retentionTone(): string {
    const rate = this.stats().retentionRate;
    if (rate >= 85) return 'green';
    if (rate >= 65) return 'gold';
    return 'rouge';
  }

  protected progressPercent(): number {
    const total = this.totalToday();
    return total === 0 ? 0 : Math.round((this.reviewedCount() * 100) / total);
  }
}
