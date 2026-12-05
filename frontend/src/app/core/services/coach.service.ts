import { inject, Injectable } from '@angular/core';
import { firstValueFrom, Observable } from 'rxjs';
import { ApiService } from '../api/api.service';
import {
  AnkiCard,
  AnkiReviewResponse,
  AnkiToday,
  ChatSendResponse,
  ChatToday,
  ChunkAnkiResponse,
  ChunksToday,
  CreateAnkiCard,
  ErrorEntry,
  FluencyToday,
  InboxAddResponse,
  QuickAddRequest,
  QuickAddResponse,
  RegisterToday,
  Theme,
  Today,
  WritingToday,
} from '../models/models';

@Injectable({ providedIn: 'root' })
export class CoachService {
  private readonly api = inject(ApiService);

  today(): Observable<Today> {
    return this.api.get<Today>('/today');
  }

  theme(): Observable<Theme> {
    return this.api.get<Theme>('/theme/current');
  }

  regenerateTheme(): Observable<Theme> {
    return this.api.post<Theme>('/theme/regenerate');
  }

  fluencyToday(): Observable<FluencyToday> {
    return this.api.get<FluencyToday>('/fluency/today');
  }

  submitFluency(payload: {
    round: number;
    durationSeconds: number;
    wordCountSpoken: number;
    transcript?: string;
  }): Observable<FluencyToday> {
    return this.api.post<FluencyToday>('/fluency/attempts', payload);
  }

  chatToday(): Observable<ChatToday> {
    return this.api.get<ChatToday>('/chat/today');
  }

  restartChat(): Observable<ChatToday> {
    return this.api.post<ChatToday>('/chat/restart');
  }

  sendChat(content: string): Observable<ChatSendResponse> {
    return this.api.post<ChatSendResponse>('/chat/messages', { content });
  }

  writingToday(): Observable<WritingToday> {
    return this.api.get<WritingToday>('/writing/today');
  }

  submitWriting(text: string): Observable<WritingToday> {
    return this.api.post<WritingToday>('/writing/submissions', { text });
  }

  chunksToday(): Observable<ChunksToday> {
    return this.api.get<ChunksToday>('/chunks/today');
  }

  addChunkToAnki(index: number): Observable<ChunkAnkiResponse> {
    return this.api.post<ChunkAnkiResponse>(`/chunks/${index}/anki`);
  }

  registerToday(): Observable<RegisterToday> {
    return this.api.get<RegisterToday>('/register/today');
  }

  submitRegister(register: string, text: string): Observable<RegisterToday> {
    return this.api.post<RegisterToday>('/register/attempts', { register, text });
  }

  ankiToday(): Observable<AnkiToday> {
    return this.api.get<AnkiToday>('/anki/today');
  }

  ankiCards(params: { q?: string; source?: string; tag?: string; dueOnly?: boolean } = {}): Observable<AnkiCard[]> {
    const query: Record<string, string | boolean> = {};
    if (params.q) query['q'] = params.q;
    if (params.source) query['source'] = params.source;
    if (params.tag) query['tag'] = params.tag;
    if (params.dueOnly) query['dueOnly'] = true;
    return this.api.get<AnkiCard[]>('/anki/cards', query);
  }

  reviewCard(id: number, quality: number): Observable<AnkiReviewResponse> {
    return this.api.post<AnkiReviewResponse>(`/anki/cards/${id}/review`, { quality });
  }

  createCard(card: CreateAnkiCard): Observable<AnkiCard> {
    return this.api.post<AnkiCard>('/anki/cards', card);
  }

  deleteCard(id: number): Observable<void> {
    return this.api.delete<void>(`/anki/cards/${id}`);
  }

  quickAdd(payload: QuickAddRequest): Observable<QuickAddResponse> {
    return this.api.post<QuickAddResponse>('/anki/quick-add', payload);
  }

  ankiInbox(): Observable<ErrorEntry[]> {
    return this.api.get<ErrorEntry[]>('/anki/inbox');
  }

  addFromInbox(id: number): Observable<InboxAddResponse> {
    return this.api.post<InboxAddResponse>(`/anki/inbox/${id}/add`);
  }

  dismissInboxEntry(id: number): Observable<void> {
    return this.api.delete<void>(`/anki/inbox/${id}`);
  }

  async first<T>(source: Observable<T>): Promise<T> {
    return firstValueFrom(source);
  }
}
