import { trace, type Tracer } from '@opentelemetry/api';
import { BatchSpanProcessor } from '@opentelemetry/sdk-trace-base';
import { WebTracerProvider, StackContextManager } from '@opentelemetry/sdk-trace-web';
import { OTLPTraceExporter } from '@opentelemetry/exporter-trace-otlp-http';
import { resourceFromAttributes } from '@opentelemetry/resources';
import {
  AlwaysOnSampler,
  ParentBasedSampler,
  TraceIdRatioBasedSampler,
} from '@opentelemetry/sdk-trace-base';
import { OTEL_CONFIG } from './telemetry.config';

let provider: WebTracerProvider | null = null;

/**
 * Initializes the browser OpenTelemetry tracer provider.
 *
 * Each API call gets its own trace (root span created by the HTTP
 * interceptor). The W3C `traceparent` header is injected manually, so the
 * Spring Boot backend — instrumented by the OpenTelemetry Java agent —
 * continues the same trace. No ambient context manager is required.
 */
export function initBrowserTracing(): void {
  if (provider) {
    return;
  }

  const exporter = new OTLPTraceExporter({
    url: `${OTEL_CONFIG.endpoint}/v1/traces`,
  });

  const sampler =
    OTEL_CONFIG.sampleRatio >= 1
      ? new AlwaysOnSampler()
      : new ParentBasedSampler({
        root: new TraceIdRatioBasedSampler(OTEL_CONFIG.sampleRatio),
      });

  provider = new WebTracerProvider({
    resource: resourceFromAttributes({
      'service.name': OTEL_CONFIG.serviceName,
      'service.version': OTEL_CONFIG.serviceVersion,
    }),
    spanProcessors: [
      new BatchSpanProcessor(exporter, {
        scheduledDelayMillis: 5000,
        maxQueueSize: 512,
        maxExportBatchSize: 64,
      }),
    ],
    sampler,
  });

  provider.register({ contextManager: new StackContextManager() });
}

export function getTracer(): Tracer {
  return trace.getTracer(OTEL_CONFIG.serviceName, OTEL_CONFIG.serviceVersion);
}
