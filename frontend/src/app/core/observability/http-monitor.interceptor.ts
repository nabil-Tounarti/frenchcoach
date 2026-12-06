import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { HttpEventType } from '@angular/common/http';
import { SpanKind, SpanStatusCode } from '@opentelemetry/api';
import { catchError, finalize, tap, throwError } from 'rxjs';
import { API_PREFIX, TELEMETRY_EVENTS_URL } from './telemetry.config';
import { getTracer } from './tracing';
import { TelemetryService, truncate } from './telemetry.service';

/**
 * Monitors every backend API call:
 *  - creates an OpenTelemetry CLIENT span (method, sanitized path, status,
 *    duration) exported to Tempo via OTLP,
 *  - injects the W3C `traceparent` header so the Java backend continues the
 *    same trace (requires the OpenTelemetry Java agent on the backend),
 *  - reports failed calls to the telemetry pipeline (Loki) without bodies
 *    or sensitive headers.
 *
 * Requests to the telemetry endpoint itself are excluded to prevent
 * recursive monitoring.
 */
export const httpMonitorInterceptor: HttpInterceptorFn = (req, next) => {
  const url = req.url;
  if (!url.startsWith(API_PREFIX) || url.startsWith(TELEMETRY_EVENTS_URL)) {
    return next(req);
  }

  const telemetry = inject(TelemetryService);
  const tracer = getTracer();
  const start = performance.now();
  const path = sanitizePath(url);

  // Root span per API call: its traceId is propagated to the backend via
  // the traceparent header, linking frontend and backend spans in one trace.
  const span = tracer.startSpan(`${req.method} ${path}`, {
    kind: SpanKind.CLIENT,
    attributes: {
      'http.request.method': req.method,
      'url.path': path,
      'server.address': location.host,
    },
  });

  const { traceId, spanId, traceFlags } = span.spanContext();
  const sampled = (traceFlags & 1) === 1 ? '01' : '00';
  const traceparent = `00-${traceId}-${spanId}-${sampled}`;
  const outgoing = req.clone({ setHeaders: { traceparent } });

  return next(outgoing).pipe(
    tap({
      next: (event) => {
        if (event.type === HttpEventType.Response) {
          span.setAttribute('http.response.status_code', event.status);
          if (event.status >= 400) {
            span.setStatus({ code: SpanStatusCode.ERROR, message: `HTTP ${event.status}` });
          }
        }
      },
      error: (err: unknown) => {
        const status = err instanceof HttpErrorResponse ? err.status : 0;
        span.setAttribute('http.response.status_code', status);
        span.setStatus({
          code: SpanStatusCode.ERROR,
          message: err instanceof Error ? err.message : 'HTTP error',
        });
        if (err instanceof Error) {
          span.recordException(err);
        }
      },
    }),
    catchError((err: unknown) => {
      const durationMs = Math.round(performance.now() - start);
      const status = err instanceof HttpErrorResponse ? err.status : 0;
      telemetry.report({
        type: 'api_error',
        name: `${req.method} ${path}`,
        message: err instanceof Error ? truncate(err.message, 300) : 'HTTP error',
        url: path,
        status: status || undefined,
        durationMs,
      });
      return throwError(() => err);
    }),
    finalize(() => {
      span.setAttribute('http.request.duration_ms', Math.round(performance.now() - start));
      span.end();
    }),
  );
};

function sanitizePath(url: string): string {
  const query = url.indexOf('?');
  const path = query >= 0 ? url.substring(0, query) : url;
  return path.length > 200 ? path.substring(0, 200) : path;
}
