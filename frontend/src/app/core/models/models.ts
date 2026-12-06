export type RegisterCode = 'ARGOT' | 'NEUTRE' | 'SOUTENU';
export type ChatRole = 'USER' | 'ASSISTANT';

export interface Article {
  title: string;
  source: string;
  url: string;
  summary: string;
}

export interface Theme {
  id: number;
  weekKey: string;
  weekStart: string;
  title: string;
  summary: string;
  keywords: string[];
  articles: Article[];
  headlines: string[];
  generatedByLlm: boolean;
}

export interface Correction {
  original: string;
  corrected: string;
  type: string;
  explanation: string;
}

export interface Vocabulary {
  term: string;
  translation: string;
  example: string;
}

export interface AnkiStats {
  total: number;
  due: number;
  reviewedToday: number;
  newToday: number;
  retentionRate: number;
}

export interface AnkiCard {
  id: number;
  front: string;
  back: string;
  explanation?: string;
  synonyms: string[];
  example?: string;
  tags: string[];
  source: string;
  easeFactor: number;
  intervalDays: number;
  repetitions: number;
  lapses: number;
  dueDate: string;
  createdAt: string;
  lastReviewedAt?: string;
}

export interface ProgressItem {
  key: string;
  label: string;
  route: string;
  done: boolean;
  detail: string;
  percent: number;
}

export interface Today {
  date: string;
  weekday: string;
  theme: Theme;
  progress: ProgressItem[];
  completed: number;
  total: number;
  streak: number;
  anki: AnkiStats;
}

export interface FluencyRound {
  round: number;
  label: string;
  seconds: number;
}

export interface FluencyAttempt {
  id: number;
  round: number;
  durationSeconds: number;
  wordCountSpoken: number;
  wpm: number;
  transcript?: string;
  createdAt: string;
}

export interface FluencyToday {
  date: string;
  title: string;
  text: string;
  wordCount: number;
  themeTitle: string;
  rounds: FluencyRound[];
  attempts: FluencyAttempt[];
  bestWpm?: number;
  completed: boolean;
}

export interface ChatMessage {
  id: number;
  role: ChatRole;
  content: string;
  corrections: Correction[];
  vocabulary: Vocabulary[];
  createdAt: string;
}

export interface ChatToday {
  date: string;
  themeTitle: string;
  messages: ChatMessage[];
}

export interface ChatSendResponse {
  userMessage: ChatMessage;
  assistantMessage: ChatMessage;
  addedToAnki: number;
  addedCards: string[];
  pendingErrors: number;
}

export interface WritingPrompt {
  id: number;
  day: string;
  title: string;
  prompt: string;
  minWords: number;
  maxWords: number;
  tips: string[];
  themeTitle: string;
}

export interface Improvement {
  issue: string;
  suggestion: string;
  example: string;
}

export interface WritingFeedback {
  score: number;
  summary: string;
  strengths: string[];
  improvements: Improvement[];
  correctedText: string;
  vocabulary: Vocabulary[];
}

export interface WritingSubmission {
  id: number;
  attemptNumber: number;
  text: string;
  wordCount: number;
  feedback: WritingFeedback;
  createdAt: string;
}

export interface WritingToday {
  date: string;
  prompt: WritingPrompt;
  submissions: WritingSubmission[];
  completed: boolean;
}

export interface Chunk {
  id: number;
  index: number;
  text: string;
  meaning: string;
  register: RegisterCode;
  example: string;
  addedToAnki: boolean;
}

export interface ChunksToday {
  date: string;
  themeTitle: string;
  chunks: Chunk[];
}

export interface RegisterOption {
  code: RegisterCode;
  label: string;
  description: string;
}

export interface RegisterExercise {
  id: number;
  day: string;
  baseText: string;
  focus: string;
  themeTitle: string;
  options: RegisterOption[];
}

export interface RegisterFeedback {
  score: number;
  feedback: string;
  corrections: Correction[];
  modelAnswer: string;
}

export interface RegisterAttempt {
  id: number;
  register: RegisterCode;
  text: string;
  feedback: RegisterFeedback;
  createdAt: string;
}

export interface RegisterToday {
  date: string;
  exercise: RegisterExercise;
  attempts: RegisterAttempt[];
  completedRegisters: RegisterCode[];
}

export interface AnkiToday {
  date: string;
  dueCards: AnkiCard[];
  stats: AnkiStats;
}

export interface AnkiReview {
  id: number;
  cardId: number;
  quality: number;
  previousInterval: number;
  newInterval: number;
  previousEase: number;
  newEase: number;
  reviewedAt: string;
}

export interface AnkiReviewResponse {
  card: AnkiCard;
  review: AnkiReview;
  stats: AnkiStats;
}

export interface ChunkAnkiResponse {
  chunk: Chunk;
  card?: AnkiCard;
  created: boolean;
}

export interface CreateAnkiCard {
  front: string;
  back: string;
  explanation?: string;
  example?: string;
  synonyms?: string[];
  tags: string[];
  source?: string;
}

export interface QuickAddRequest {
  term: string;
  context?: string;
  source?: string;
}

export interface QuickAddResponse {
  card: AnkiCard;
  created: boolean;
}

export interface ErrorEntry {
  id: number;
  source: string;
  original: string;
  corrected: string;
  explanation?: string;
  context?: string;
  type?: string;
  status: 'PENDING' | 'ADDED' | 'DISMISSED';
  cardId?: number;
  errorDay: string;
  createdAt: string;
}

export interface InboxAddResponse {
  entry: ErrorEntry;
  card: AnkiCard;
}
