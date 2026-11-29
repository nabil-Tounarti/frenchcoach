import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    title: "Aujourd'hui · French Coach",
    loadComponent: () => import('./features/today/today.component').then((m) => m.TodayComponent),
  },
  {
    path: 'fluency',
    title: 'Fluence 4/3/2 · French Coach',
    loadComponent: () => import('./features/fluency/fluency.component').then((m) => m.FluencyComponent),
  },
  {
    path: 'chat',
    title: 'Chat avec Léo · French Coach',
    loadComponent: () => import('./features/chat/chat.component').then((m) => m.ChatComponent),
  },
  {
    path: 'writing',
    title: 'Écriture du jour · French Coach',
    loadComponent: () => import('./features/writing/writing.component').then((m) => m.WritingComponent),
  },
  {
    path: 'chunks',
    title: 'Chunks · French Coach',
    loadComponent: () => import('./features/chunks/chunks.component').then((m) => m.ChunksComponent),
  },
  {
    path: 'register',
    title: 'Registres · French Coach',
    loadComponent: () => import('./features/register/register.component').then((m) => m.RegisterComponent),
  },
  {
    path: 'anki',
    title: 'Anki · French Coach',
    loadComponent: () => import('./features/anki/anki.component').then((m) => m.AnkiComponent),
  },
  { path: '**', redirectTo: '' },
];
