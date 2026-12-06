import { Injectable } from '@angular/core';
import { TELEMETRY_EVENTS_URL } from './telemetry.config';

export interface TelemetryEvent {
  type: 'error' | 'unhandled_rejection' | 'api_error' | 'api_call' | 'navigation';
  name?: string;
  message?: string;
  stack?: string;
  url?: string;
  status?: number;
  durationMs?: number;
  timestamp?: number;
}

const MAX_QUEUE = 100;
const MAX_FIELD = 1024;
const FLUSH_INTERVAL_MS = 10_000;
const FLUSH_THRESHOLD = 20;

/**
 * Batches frontend telemetry events and ships them to the backend
 * (`/api/telemetry/events`), which forwards them to the structured log
 * pipeline (Loki) and Micrometer counters.
 *
 * Transport uses raw `fetch` (not HttpClient) so telemetry can never be
 * re-intercepted or traced recursively. Delivery is best-effort: failures
 * are dropped silently to avoid telemetry loops.
 */
@Injectable({ providedIn: 'root' })
export class TelemetryService {
  private readonly queue: TelemetryEvent[] = [];
  private timer: ReturnType<typeof setInterval> | null = null;
  private listenersInstalled = false;

  /** Lazily installs global listeners and the periodic flush. */
  init(): void {
    if (this.listenersInstalled) {
      return;
    }
    this.listenersInstalled = true;

    window.addEventListener('unhandledrejection', (event) => {
      const reason = event.reason;
      this.report({
        type: 'unhandled_rejection',
        name: reason instanceof Error ? reason.name : 'UnhandledRejection',
        message: truncate(reason instanceof Error ? reason.message : String(reason)),
        url: location.pathname,
        timestamp: Date.now(),
      });
    });

    window.addEventListener('pagehide', () => this.flush());

    this.timer = setInterval(() => this.flush(), FLUSH_INTERVAL_MS);
  }

  report(event: TelemetryEvent): void {
    if (this.queue.length >= MAX_QUEUE) {
      this.queue.shift();
    }
    this.queue.push({ ...event, timestamp: event.timestamp ?? Date.now() });
    if (this.queue.length >= FLUSH_THRESHOLD) {
      this.flush();
    }
  }

  flush(): void {
    if (this.queue.length === 0) {
      return;
    }
    const events = this.queue.splice(0, this.queue.length);
    const body = JSON.stringify({ events });
    try {
      void fetch(TELEMETRY_EVENTS_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body,
        keepalive: true,
        credentials: 'same-origin',
      }).catch(() => {
        // Best effort: drop the batch rather than risk a retry loop.
      });
    } catch {
      // Ignore transport errors (e.g. offline).
    }
  }
}

export function truncate(value: string, max = MAX_FIELD): string {
  return value.length > max ? value.substring(0, max) : value;
}
