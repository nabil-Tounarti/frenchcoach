import { ChangeDetectionStrategy, Component, ElementRef, computed, inject, signal, viewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { CoachService } from '../../core/services/coach.service';
import { errorMessage, ToastService } from '../../core/services/toast.service';
import { ChatMessage, ChatToday, Correction, Vocabulary } from '../../core/models/models';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'app-chat',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, PageHeaderComponent, IconComponent],
  templateUrl: './chat.component.html',
  styleUrl: './chat.component.scss',
})
export class ChatComponent {
  private readonly coach = inject(CoachService);
  private readonly toast = inject(ToastService);
  private readonly scrollHost = viewChild<ElementRef<HTMLElement>>('scrollHost');

  protected readonly data = signal<ChatToday | null>(null);
  protected readonly loading = signal(true);
  protected readonly sending = signal(false);
  protected readonly restarting = signal(false);
  protected readonly draft = signal('');
  protected readonly selectedTerm = signal('');
  protected readonly selectedContext = signal('');
  protected readonly adding = signal(false);

  protected readonly messages = computed<ChatMessage[]>(() => this.data()?.messages ?? []);
  protected readonly canSend = computed(() => this.draft().trim().length > 0 && !this.sending());
  protected readonly charCount = computed(() => this.draft().length);

  protected readonly starters = [
    'Raconte-moi ta journée en trois phrases.',
    "Quel est ton avis sur le thème de la semaine ?",
    'Corrige-moi : je veux parler plus naturellement.',
    'Donne-moi cinq expressions utiles sur ce thème.',
  ];

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    try {
      const data = await this.coach.first(this.coach.chatToday());
      this.data.set(data);
      this.scrollToEnd();
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  protected async restart(): Promise<void> {
    if (this.restarting()) return;
    this.restarting.set(true);
    try {
      const data = await this.coach.first(this.coach.restartChat());
      this.data.set(data);
      this.draft.set('');
      this.clearSelection();
      this.toast.success('Nouvelle conversation démarrée !');
      this.scrollToEnd();
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.restarting.set(false);
    }
  }

  protected onInput(event: Event): void {
    this.draft.set((event.target as HTMLTextAreaElement).value);
  }

  protected onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      void this.send();
    }
  }

  protected useStarter(text: string): void {
    this.draft.set(text);
  }

  protected async send(): Promise<void> {
    const content = this.draft().trim();
    if (!content || this.sending()) return;

    this.sending.set(true);
    const optimistic: ChatMessage = {
      id: -Date.now(),
      role: 'USER',
      content,
      corrections: [],
      vocabulary: [],
      createdAt: new Date().toISOString(),
    };
    const current = this.data();
    if (current) {
      this.data.set({ ...current, messages: [...current.messages, optimistic] });
    }
    this.draft.set('');
    this.scrollToEnd();

    try {
      const response = await this.coach.first(this.coach.sendChat(content));
      const base = this.data();
      if (base) {
        this.data.set({
          ...base,
          messages: [...base.messages.filter((message) => message.id !== optimistic.id), response.userMessage, response.assistantMessage],
        });
      }
      if (response.pendingErrors > 0) {
        this.toast.info(
          `${response.pendingErrors} erreur(s) ajoutée(s) à la boîte Anki : ouvre Anki pour les transformer en cartes.`,
        );
      }
      this.scrollToEnd();
    } catch (error) {
      this.toast.error(errorMessage(error));
      const base = this.data();
      if (base) {
        this.data.set({ ...base, messages: base.messages.filter((message) => message.id !== optimistic.id) });
      }
      this.draft.set(content);
    } finally {
      this.sending.set(false);
    }
  }

  /**
   * The learner can select any word or expression in the conversation and add
   * it to Anki in one click. The selection is captured on mouseup/keyup, then
   * enriched by the backend (definition, explanation, example, synonyms).
   */
  protected onSelection(): void {
    const selection = window.getSelection();
    const term = selection?.toString().replace(/\s+/g, ' ').trim() ?? '';
    if (!term || term.length > 80) {
      return;
    }
    const anchor = selection?.anchorNode;
    const element = anchor instanceof Element ? anchor : anchor?.parentElement;
    const bubble = element?.closest('.bubble-body');
    const context = bubble?.querySelector('.content')?.textContent?.trim() ?? '';
    this.selectedTerm.set(term);
    this.selectedContext.set(context);
  }

  protected clearSelection(): void {
    this.selectedTerm.set('');
    this.selectedContext.set('');
    window.getSelection()?.removeAllRanges();
  }

  protected async addSelectionToAnki(): Promise<void> {
    await this.quickAdd(this.selectedTerm(), this.selectedContext());
    this.clearSelection();
  }

  protected async addCorrection(correction: Correction): Promise<void> {
    const term = correction.corrected || correction.original;
    await this.quickAdd(term, correction.original + ' → ' + correction.corrected);
  }

  protected async addVocabulary(item: Vocabulary): Promise<void> {
    await this.quickAdd(item.term, item.example);
  }

  private async quickAdd(term: string, context: string): Promise<void> {
    const clean = term.trim();
    if (!clean || this.adding()) {
      return;
    }
    this.adding.set(true);
    try {
      const response = await this.coach.first(this.coach.quickAdd({ term: clean, context, source: 'CHAT' }));
      if (response.created) {
        this.toast.success(`« ${clean} » ajouté à Anki avec définition, exemple et synonymes.`);
      } else {
        this.toast.info(`« ${clean} » est déjà dans ton deck Anki.`);
      }
    } catch (error) {
      this.toast.error(errorMessage(error));
    } finally {
      this.adding.set(false);
    }
  }

  protected timeOf(message: ChatMessage): string {
    return new Date(message.createdAt).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
  }

  private scrollToEnd(): void {
    setTimeout(() => {
      const host = this.scrollHost()?.nativeElement;
      if (host) {
        host.scrollTop = host.scrollHeight;
      }
    }, 60);
  }
}
