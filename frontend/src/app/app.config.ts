import {
  ApplicationConfig,
  ErrorHandler,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import { provideRouter, withInMemoryScrolling } from '@angular/router';
import { routes } from './app.routes';
import { httpMonitorInterceptor } from './core/observability/http-monitor.interceptor';
import { MonitoringErrorHandler } from './core/observability/error.handler';
import { TelemetryService } from './core/observability/telemetry.service';
import { initBrowserTracing } from './core/observability/tracing';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideAppInitializer(() => {
      initBrowserTracing();
      inject(TelemetryService).init();
    }),
    { provide: ErrorHandler, useClass: MonitoringErrorHandler },
    provideRouter(
      routes,
      withInMemoryScrolling({ scrollPositionRestoration: 'top', anchorScrolling: 'enabled' }),
    ),
    provideHttpClient(withFetch(), withInterceptors([httpMonitorInterceptor])),
  ],
};
