import { inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { CoachService } from './coach.service';
import { Today } from '../models/models';

/**
 * Single source of truth for the dashboard payload.
 * The app shell and the today page both need it on first load; the in-flight
 * promise is shared so the API is called exactly once.
 */
@Injectable({ providedIn: 'root' })
export class TodayStore {
  private readonly coach = inject(CoachService);

  readonly data = signal<Today | null>(null);
  readonly loading = signal(false);

  private inFlight: Promise<Today> | null = null;

  refresh(): Promise<Today> {
    if (this.inFlight) {
      return this.inFlight;
    }
    this.loading.set(true);
    const request = firstValueFrom(this.coach.today())
      .then((data) => {
        this.data.set(data);
        return data;
      })
      .finally(() => {
        this.loading.set(false);
        this.inFlight = null;
      });
    this.inFlight = request;
    return request;
  }
}
