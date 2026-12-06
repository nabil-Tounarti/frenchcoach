/**
 * Browser-side observability configuration.
 *
 * Defaults target the local development stack: traces are sent to the OTLP
 * HTTP endpoint exposed by the OpenTelemetry Collector through the Angular
 * dev-server proxy (`/otel` -> http://localhost:4318). Telemetry events are
 * posted to the backend at `/api/telemetry/events`.
 *
 * Override at runtime before bootstrap (e.g. in index.html):
 *   window.__FC_OTEL__ = { endpoint: 'https://otel.example.com', sampleRatio: 0.1 };
 */

export interface OtelBrowserConfig {
  /** Base URL of the OTLP HTTP collector. Traces are POSTed to `${endpoint}/v1/traces`. */
  endpoint: string;
  /** Fraction of traces to record (0..1). Errors are always recorded. */
  sampleRatio: number;
  serviceName: string;
  serviceVersion: string;
}

declare global {
  interface Window {
    __FC_OTEL__?: Partial<OtelBrowserConfig>;
  }
}

const override =
  typeof window !== 'undefined' ? (window.__FC_OTEL__ ?? {}) : {};

export const OTEL_CONFIG: OtelBrowserConfig = {
  endpoint: override.endpoint ?? '/otel',
  sampleRatio: override.sampleRatio ?? 1,
  serviceName: override.serviceName ?? 'french-coach-frontend',
  serviceVersion: override.serviceVersion ?? '0.0.0',
};

/** Path prefix of backend API calls that must be monitored. */
export const API_PREFIX = '/api';

/** Backend endpoint receiving batched frontend telemetry events. */
export const TELEMETRY_EVENTS_URL = '/api/telemetry/events';
