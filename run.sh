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
(
  cd "$BACKEND"
  mvn -q spring-boot:run -Dspring-boot.run.arguments="--server.port=$BACKEND_PORT"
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
