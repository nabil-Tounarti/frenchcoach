package com.frenchcoach.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import net.logstash.logback.argument.StructuredArguments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/**
 * Receives batched telemetry events from the Angular frontend (JS errors,
 * unhandled rejections, failed/slow API calls) and forwards them to the
 * structured log pipeline (Loki) plus bounded Micrometer counters.
 *
 * Events are expected to be pre-sanitized by the client: no tokens, no
 * credentials, no request/response bodies. Strings are truncated defensively.
 */
@RestController
@RequestMapping("/api/telemetry")
@Validated
public class TelemetryController {

    private static final Logger log = LoggerFactory.getLogger("FRONTEND_TELEMETRY");

    private static final int MAX_EVENTS = 100;
    private static final int MAX_FIELD = 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "error", "unhandled_rejection", "api_error", "api_call", "navigation");

    private final MeterRegistry meterRegistry;

    public TelemetryController(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public record TelemetryEvent(
            @NotBlank @Size(max = 64) String type,
            @Size(max = MAX_FIELD) String name,
            @Size(max = MAX_FIELD) String message,
            @Size(max = MAX_FIELD) String stack,
            @Size(max = MAX_FIELD) String url,
            Integer status,
            Long durationMs,
            Long timestamp) {
    }

    public record TelemetryBatch(@Valid @Size(max = MAX_EVENTS) List<TelemetryEvent> events) {
    }

    @PostMapping("/events")
    public ResponseEntity<Void> ingest(@RequestBody @Valid TelemetryBatch batch) {
        if (batch.events() == null) {
            return ResponseEntity.noContent().build();
        }
        for (TelemetryEvent event : batch.events()) {
            if (event.type() == null || !ALLOWED_TYPES.contains(event.type())) {
                continue;
            }
            boolean isError = "error".equals(event.type())
                    || "unhandled_rejection".equals(event.type())
                    || "api_error".equals(event.type());

            if (isError) {
                log.warn("frontend telemetry",
                        StructuredArguments.kv("event_type", event.type()),
                        StructuredArguments.kv("event_name", truncate(event.name())),
                        StructuredArguments.kv("event_message", truncate(event.message())),
                        StructuredArguments.kv("event_stack", truncate(event.stack())),
                        StructuredArguments.kv("event_url", truncate(event.url())),
                        StructuredArguments.kv("event_status", event.status()),
                        StructuredArguments.kv("event_duration_ms", event.durationMs()),
                        StructuredArguments.kv("event_timestamp", event.timestamp()));
            } else {
                log.info("frontend telemetry",
                        StructuredArguments.kv("event_type", event.type()),
                        StructuredArguments.kv("event_name", truncate(event.name())),
                        StructuredArguments.kv("event_url", truncate(event.url())),
                        StructuredArguments.kv("event_status", event.status()),
                        StructuredArguments.kv("event_duration_ms", event.durationMs()),
                        StructuredArguments.kv("event_timestamp", event.timestamp()));
            }

            Counter.builder("frontend.events")
                    .tag("type", event.type())
                    .tag("status_class", statusClass(event.status()))
                    .register(meterRegistry)
                    .increment();
        }
        return ResponseEntity.noContent().build();
    }

    private String statusClass(Integer status) {
        if (status == null) {
            return "none";
        }
        return status / 100 + "xx";
    }

    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() > MAX_FIELD ? value.substring(0, MAX_FIELD) : value;
    }
}
