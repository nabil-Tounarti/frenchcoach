# Observability & Monitoring — French Coach

Complete observability stack for the Angular frontend + Spring Boot backend:
metrics (Prometheus), logs (Loki), distributed traces (Tempo), visualization
and alerting (Grafana), telemetry fan-out (OpenTelemetry Collector).

## Architecture

```
Angular (browser) ──OTLP/HTTP──▶ OTel Collector ──▶ Tempo (traces)
     │ traceparent header            │
     ▼                               ├──▶ Prometheus (spanmetrics + app metrics)
Spring Boot API ◀──W3C trace─────────┤
     │ OTel Java agent ──OTLP/gRPC──▶│
     │                               └──▶ Loki (logs)
     ├──▶ Actuator /actuator/prometheus ──▶ Prometheus scrape
     └──▶ logs/*.json.log ──▶ Promtail ──▶ Loki
```

- **Metrics**: Spring Boot Actuator + Micrometer → Prometheus registry.
  HTTP server metrics (`http_server_requests_seconds_*`) provide per-endpoint
  counts, status codes, latency histogram (p50/p95/p99).
- **Traces**: OpenTelemetry. The Angular interceptor creates a root CLIENT
  span per API call and injects the W3C `traceparent` header; the Java agent
  on the backend continues the same trace (HTTP → service → JDBC → outbound
  HTTP client spans).
- **Logs**: Logback JSON appender → `backend/logs/frenchcoach.json.log` →
  Promtail → Loki. MDC carries `trace_id`, `span_id`, `http.method`,
  `http.route`, `http.status`, `http.duration_ms` on every line.
- **Frontend errors**: batched to `POST /api/telemetry/events` → structured
  log → Loki + `frontend.events` Micrometer counter.

## Prerequisites

- Docker + Docker Compose
- Backend running on the host: `cd backend && mvn spring-boot:run`
  (management/actuator on port **8081**, app on **8080**)
- Frontend running on the host: `cd frontend && npm start`
  (dev proxy forwards `/api` → 8080 and `/otel` → collector 4318)

## Start the monitoring stack

```bash
docker compose -f docker-compose.monitoring.yml up -d
```

| Service    | URL                     | Credentials              |
|------------|-------------------------|--------------------------|
| Grafana    | http://localhost:3000    | admin / admin (override with `GRAFANA_ADMIN_USER` / `GRAFANA_ADMIN_PASSWORD`) |
| Prometheus | http://localhost:9090    | —                        |
| Loki       | http://localhost:3100    | —                        |
| Tempo      | http://localhost:3200    | —                        |
| Collector  | OTLP gRPC 4317 / HTTP 4318 | —                     |

Stop: `docker compose -f docker-compose.monitoring.yml down`
(append `-v` to also delete metrics/logs/traces data).

## Enable distributed tracing on the backend

Tracing uses the **OpenTelemetry Java agent** (auto-instrumentation: HTTP
server, JDBC/Hibernate, `java.net.http` client used for LLM/news calls).

```bash
# One-time download (~50 MB)
mkdir -p backend/.otel
curl -L -o backend/.otel/opentelemetry-javaagent.jar \
  https://github.com/openapitools/opentelemetry-java-instrumentation/releases/latest/download/opentelemetry-javaagent.jar

# Run the backend with the agent
cd backend
OTEL_SERVICE_NAME=french-coach \
OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4318 \
OTEL_TRACES_SAMPLER=parentbased_traceidratio \
OTEL_TRACES_SAMPLER_ARG=1.0 \
java -javaagent:.otel/opentelemetry-javaagent.jar \
     -jar target/french-coach-1.0.0.jar
```

Or with Maven (add to `run.sh` / your run command):

```bash
mvn spring-boot:run \
  -Dspring-boot.run.jvmArguments="-javaagent:$PWD/.otel/opentelemetry-javaagent.jar" \
  -Dspring-boot.run.environment.OTEL_SERVICE_NAME=french-coach \
  -Dspring-boot.run.environment.OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4318
```

Useful agent env vars:

| Variable | Default | Purpose |
|---|---|---|
| `OTEL_SERVICE_NAME` | `french-coach` | Service name in Tempo |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | `http://localhost:4318` | Collector endpoint |
| `OTEL_TRACES_SAMPLER` / `_ARG` | `parentbased_traceidratio` / `1.0` | Sampling ratio (lower in prod) |
| `OTEL_METRICS_EXPORTER` | `none` | Keep `none`: Micrometer/Prometheus handles metrics |
| `OTEL_LOGS_EXPORTER` | `none` | Logs go through Promtail instead |

Without the agent the app works normally — you just get no traces and no
`trace_id`/`span_id` in logs.

## Frontend configuration

Browser tracing is enabled by default. Traces are exported to
`/otel/v1/traces` (dev proxy → collector). To override (e.g. production):

```html
<script>
  window.__FC_OTEL__ = {
    endpoint: 'https://otel.example.com',   // collector base URL
    sampleRatio: 0.1                        // 0..1
  };
</script>
```

must be set before the app bundle loads (e.g. in `index.html`).

## Grafana

Dashboard **French Coach — Observability** is provisioned automatically
(folder *French Coach*). Sections:

- **Application Overview** — request count, req/s, instances, error %, avg/p95/p99.
- **API Monitoring** — most called APIs, slowest APIs, highest error rates,
  status distribution, volume per endpoint.
- **Error Monitoring** — errors by status, frontend vs backend errors,
  recent error logs.
- **JVM Monitoring** — heap/non-heap, GC pauses, CPU, threads, HikariCP.
- **Distributed Tracing** — Tempo trace search, service map, trace volume.

### Example Prometheus queries

```promql
# Requests per second
sum(rate(http_server_requests_seconds_count{job="french-coach"}[5m]))

# Error ratio
sum(rate(http_server_requests_seconds_count{job="french-coach",status=~"5.."}[5m]))
/ sum(rate(http_server_requests_seconds_count{job="french-coach"}[5m]))

# p95 latency per endpoint
histogram_quantile(0.95,
  sum by (le, uri) (rate(http_server_requests_seconds_bucket{job="french-coach"}[5m])))

# Slowest endpoints (avg)
topk(10,
  sum by (uri) (rate(http_server_requests_seconds_sum{job="french-coach"}[15m]))
  / sum by (uri) (rate(http_server_requests_seconds_count{job="french-coach"}[15m])))

# Top error endpoints
topk(10,
  sum by (uri) (rate(http_server_requests_seconds_count{job="french-coach",status=~"5.."}[15m])))
```

### Example LogQL (Loki / Grafana Explore)

```logql
# All backend errors
{job="french-coach", level="ERROR"}

# Everything for one trace (get trace_id from Tempo or a log line)
{job="french-coach"} | json | trace_id="4bf92f3577b34da6a3ce929d0e0e4736"

# Frontend errors only
{job="french-coach"} | json | event_type=~"error|unhandled_rejection|api_error"

# Slow requests (> 1s) from access logs
{job="french-coach"} | json | duration_ms > 1000
```

### Traces (Tempo)

- Grafana → Explore → Tempo → search `{ resource.service.name = "french-coach" }`
  or paste a `trace_id` / `traceparent` value.
- Each browser API call is a root CLIENT span (`french-coach-frontend`); the
  backend continues it (`french-coach`), followed by JDBC and outbound HTTP
  client spans — one trace covers Angular → API → DB → external APIs.
- In Loki, click a `trace_id` field (derived field) to jump to Tempo;
  in Tempo, "Logs for this span" jumps back to Loki.

## Alerts

Provisioned in `monitoring/grafana/provisioning/alerting/alerts.yml`
(edit thresholds there and restart Grafana):

- API 5xx error rate > 5 % (5m)
- API p95 latency > 2 s (10m)
- Backend scrape target down (2m)
- JVM heap > 85 % (10m)
- Process CPU > 90 % (10m)
- HTTP 500 rate > 0.2 req/s (5m)

## Security notes

- Actuator is exposed **only** on the management port (8081), not on the
  public app port (8080). Restrict 8081 to Prometheus/Grafana networks.
- No passwords, tokens, Authorization headers or bodies are logged or
  traced. Frontend telemetry is sanitized (query strings stripped, fields
  truncated) and the backend re-validates/truncates defensively.
- Metric labels are bounded (`uri` uses Spring route templates like
  `/api/chat/{id}`, never raw IDs; `status_class` is `2xx/4xx/5xx`).
- Trace sampling is configurable (`OTEL_TRACES_SAMPLER_ARG`,
  `window.__FC_OTEL__.sampleRatio`). The collector drops health-check spans.
- Telemetry export is asynchronous/batched; collector downtime never blocks
  requests.

## Adding monitoring to a new service

1. Add `spring-boot-starter-actuator` + `micrometer-registry-prometheus`,
   expose `/actuator/prometheus` on a management port.
2. Attach the OTel Java agent with `OTEL_SERVICE_NAME=<new-service>`.
3. Add a scrape job in `monitoring/prometheus/prometheus.yml`.
4. If it serves a browser UI, reuse `frontend/src/app/core/observability/`
   (set `serviceName` via `window.__FC_OTEL__`).
