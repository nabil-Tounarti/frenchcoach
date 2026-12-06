#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# French Coach — start the Spring Boot API and the Angular dev server.
# ---------------------------------------------------------------------------
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND="$ROOT/backend"
FRONTEND="$ROOT/frontend"

BACKEND_PORT="${BACKEND_PORT:-8080}"
FRONTEND_PORT="${FRONTEND_PORT:-4200}"

log() { printf '\033[1;34m[french-coach]\033[0m %s\n' "$*"; }
fail() { printf '\033[1;31m[french-coach]\033[0m %s\n' "$*" >&2; exit 1; }

command -v mvn >/dev/null 2>&1 || fail "Maven introuvable. Installe Maven 3.9+ puis relance."
command -v npm >/dev/null 2>&1 || fail "npm introuvable. Installe Node.js 22.12+ puis relance."

if [ ! -d "$FRONTEND/node_modules" ]; then
  log "Installation des dépendances frontend…"
  (cd "$FRONTEND" && npm install)
fi

if [ -z "${GEMINI_API_KEY:-}" ] && [ -z "${GROQ_API_KEY:-}" ]; then
  log "Aucune clé LLM (GEMINI_API_KEY / GROQ_API_KEY) : le mode hors-ligne (contenu local) sera utilisé."
else
  log "Clé(s) LLM détectée(s) : génération activée (round-robin + bascule automatique Google/Groq)."
fi

cleanup() {
  if [ -n "${BACKEND_PID:-}" ] && kill -0 "$BACKEND_PID" 2>/dev/null; then
    log "Arrêt du backend…"
    kill "$BACKEND_PID" 2>/dev/null || true
    wait "$BACKEND_PID" 2>/dev/null || true
  fi
}
trap cleanup EXIT INT TERM

log "Démarrage du backend sur http://localhost:$BACKEND_PORT"

# Optional OpenTelemetry Java agent for distributed tracing.
# Set OTEL_JAVAAGENT=/path/to/opentelemetry-javaagent.jar or drop the jar in
# backend/.otel/. Traces are exported to OTEL_EXPORTER_OTLP_ENDPOINT (default
# http://localhost:4318, the monitoring stack collector).
OTEL_AGENT="${OTEL_JAVAAGENT:-$BACKEND/.otel/opentelemetry-javaagent.jar}"
OTEL_JVM_ARGS=""
OTEL_ENV_ARGS=""
if [ -n "${OTEL_JAVAAGENT:-}" ] || [ -f "$OTEL_AGENT" ]; then
  if [ ! -f "$OTEL_AGENT" ]; then
    fail "OTEL_JAVAAGENT pointe vers un fichier inexistant : $OTEL_AGENT"
  fi
  OTEL_JVM_ARGS="-javaagent:$OTEL_AGENT"
  OTEL_ENV_ARGS="-Dspring-boot.run.environment.OTEL_SERVICE_NAME=${OTEL_SERVICE_NAME:-french-coach} -Dspring-boot.run.environment.OTEL_EXPORTER_OTLP_ENDPOINT=${OTEL_EXPORTER_OTLP_ENDPOINT:-http://localhost:4318}"
  log "OpenTelemetry agent activé : $OTEL_AGENT"
fi

MVN_ARGS=(
  -q spring-boot:run
  "-Dspring-boot.run.arguments=--server.port=$BACKEND_PORT"
)
if [ -n "$OTEL_JVM_ARGS" ]; then
  MVN_ARGS+=("-Dspring-boot.run.jvmArguments=$OTEL_JVM_ARGS")
fi
if [ -n "$OTEL_ENV_ARGS" ]; then
  # shellcheck disable=SC2206
  OTEL_ENV_ARR=($OTEL_ENV_ARGS)
  MVN_ARGS+=("${OTEL_ENV_ARR[@]}")
fi

(
  cd "$BACKEND"
  mvn "${MVN_ARGS[@]}"
) &
BACKEND_PID=$!

log "Attente de l'API…"
READY=0
for _ in $(seq 1 120); do
  if ! kill -0 "$BACKEND_PID" 2>/dev/null; then
    fail "Le backend s'est arrêté. Consulte les logs ci-dessus."
  fi
  if curl -fsS --max-time 2 "http://localhost:$BACKEND_PORT/api/today" >/dev/null 2>&1; then
    READY=1
    break
  fi
  sleep 1
done

if [ "$READY" -ne 1 ]; then
  fail "L'API n'a pas répondu sur le port $BACKEND_PORT après 120 s."
fi

log "Backend prêt. Frontend : http://localhost:$FRONTEND_PORT"
log "H2 console : http://localhost:$BACKEND_PORT/h2-console"
log "Ctrl+C pour tout arrêter."

cd "$FRONTEND"
npm start -- --port "$FRONTEND_PORT" --proxy-config proxy.conf.json
