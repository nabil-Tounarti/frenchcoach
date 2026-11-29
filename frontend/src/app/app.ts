import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { TodayStore } from './core/services/today.store';
import { IconComponent } from './shared/components/icon.component';
import { ToastHostComponent } from './shared/components/toast-host.component';

interface NavItem {
  path: string;
  label: string;
  icon: string;
  exact?: boolean;
  key: string;
}

@Component({
  selector: 'app-root',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, IconComponent, ToastHostComponent],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  private readonly store = inject(TodayStore);
  private readonly router = inject(Router);

  protected readonly nav: NavItem[] = [
    { path: '/', label: "Aujourd'hui", icon: 'home', exact: true, key: 'today' },
    { path: '/fluency', label: 'Fluence 4/3/2', icon: 'mic', key: 'fluency' },
    { path: '/chat', label: 'Chat avec Léo', icon: 'chat', key: 'chat' },
    { path: '/writing', label: 'Écriture du jour', icon: 'pen', key: 'writing' },
    { path: '/chunks', label: 'Chunks', icon: 'layers', key: 'chunks' },
    { path: '/register', label: 'Registres', icon: 'shuffle', key: 'register' },
    { path: '/anki', label: 'Anki', icon: 'cards', key: 'anki' },
  ];

  protected readonly today = this.store.data;
  protected readonly menuOpen = signal(false);
  protected readonly year = new Date().getFullYear();

  protected readonly streak = computed(() => this.today()?.streak ?? 0);
  protected readonly completed = computed(() => this.today()?.completed ?? 0);
  protected readonly total = computed(() => this.today()?.total ?? 6);
  protected readonly progressPercent = computed(() => {
    const total = this.total();
    return total === 0 ? 0 : Math.round((this.completed() * 100) / total);
  });
  protected readonly due = computed(() => this.today()?.anki.due ?? 0);

  constructor() {
    this.router.events
      .pipe(
        filter((event): event is NavigationEnd => event instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.loadToday());
    this.loadToday();
  }

  protected closeMenu(): void {
    this.menuOpen.set(false);
  }

  private async loadToday(): Promise<void> {
    try {
      await this.store.refresh();
    } catch {
      // The dashboard surfaces connection errors; the shell stays quiet.
    }
  }
}
