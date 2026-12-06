import { ErrorHandler, Injectable, inject } from '@angular/core';
import { TelemetryService, truncate } from './telemetry.service';

/**
 * Global Angular error handler: reports uncaught runtime errors to the
 * telemetry pipeline, then delegates to the default console logging so
 * existing behavior is preserved.
 */
@Injectable()
export class MonitoringErrorHandler implements ErrorHandler {
  private readonly telemetry = inject(TelemetryService);

  handleError(error: unknown): void {
    try {
      const err = error instanceof Error ? error : new Error(String(error));
      this.telemetry.report({
        type: 'error',
        name: err.name || 'Error',
        message: truncate(err.message || 'Unknown error', 500),
        stack: err.stack ? truncate(err.stack, 2000) : undefined,
        url: location.pathname,
        timestamp: Date.now(),
      });
    } catch {
      // Telemetry must never break error handling.
    }
    console.error(error);
  }
}
