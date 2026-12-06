# French Coach

A personal French training application for learners at B2 level aiming for C2/native proficiency. Features weekly themes from real news, daily exercises, and a central Anki-like error tracking system with SM-2 spaced repetition.

## Features

- **Weekly Theme**: Automatically generated from Le Monde RSS news using LLM
- **4/3/2 Fluency Drill**: Daily 300-450 word text with timer-based speaking practice
- **Chat with Corrections**: WhatsApp-style chat with Léo, featuring real-time error correction
- **Daily Writing**: 300-400 word writing prompts with detailed feedback and rewrite stage
- **Chunks**: 10-12 formulaic sequences per day across different registers
- **Register Switching**: Practice rewriting texts in ARGOT, NEUTRE, and SOUTENU registers
- **Anki System**: Central flashcard system with SM-2 algorithm, error tracking, and vocabulary enrichment

## Tech Stack

### Backend
- Java 17
- Spring Boot 3.5
- Maven
- H2 Database
- OpenAI-compatible LLM API (LLM@CIB)

### Frontend
- Angular 22
- Standalone components
- Signals
- SCSS
- TypeScript

## Prerequisites

- Java 17+
- Maven 3.6+
- Node.js 18+
- npm 9+
- GEMINI_API_KEY environment variable

## Setup

### 1. Set Environment Variables

```bash
export GEMINI_API_KEY=your_api_key_here
```

### 2. Backend Setup

```bash
cd backend
mvn clean install
```

### 3. Frontend Setup

```bash
cd frontend
npm install
```

## Running the Application

### Option 1: Using the run script

```bash
./run.sh
```

### Option 2: Manual start

**Backend:**
```bash
cd backend
mvn spring-boot:run
```

**Frontend:**
```bash
cd frontend
npm start
```

The application will be available at:
- Frontend: http://localhost:4200
- Backend API: http://localhost:8080
- H2 Console: http://localhost:8080/h2-console

## API Endpoints

### Theme
- `GET /api/theme/current` - Get current weekly theme
- `POST /api/theme/regenerate` - Regenerate theme for current week

### Today Dashboard
- `GET /api/today` - Get today's progress and theme

### Fluency
- `GET /api/fluency/today` - Get today's fluency exercise
- `POST /api/fluency/attempts` - Submit fluency attempt

### Chat
- `GET /api/chat/today` - Get today's chat messages
- `POST /api/chat/messages` - Send chat message (returns corrections and the number of errors queued in Anki)
- `POST /api/chat/restart` - Start a fresh conversation on the same weekly theme

### Writing
- `GET /api/writing/today` - Get today's writing prompt
- `POST /api/writing/submissions` - Submit writing

### Chunks
- `GET /api/chunks/today` - Get today's chunks
- `POST /api/chunks/{index}/anki` - Add chunk to Anki

### Register
- `GET /api/register/today` - Get today's register exercises
- `POST /api/register/attempts` - Submit register attempt

### Anki
- `GET /api/anki/today` - Get today's Anki cards
- `GET /api/anki/cards` - Browse Anki cards
- `POST /api/anki/cards` - Create new Anki card
- `POST /api/anki/cards/{id}/review` - Review Anki card
- `DELETE /api/anki/cards/{id}` - Delete Anki card
- `POST /api/anki/quick-add` - Add a selected word/expression; the backend builds the full card
- `GET /api/anki/inbox` - Errors reported by the chat, writing and register modules
- `POST /api/anki/inbox/{id}/add` - Turn an inbox error into a complete Anki card
- `DELETE /api/anki/inbox/{id}` - Dismiss an inbox error

## Configuration

### Backend Configuration

Edit `backend/src/main/resources/application.yml`:

```yaml
llm:
  timeout-seconds: 180
  # Les appels tournent en round-robin entre ces fournisseurs compatibles OpenAI.
  # Si l'un atteint sa limite de débit (ou échoue), l'autre est essayé automatiquement.
  # Un fournisseur sans clé API est ignoré.
  providers:
    - name: google
      base-url: ${LLM_BASE_URL:https://generativelanguage.googleapis.com/v1beta/openai}
      api-key: ${GEMINI_API_KEY:}
      model:
        fast: ${LLM_MODEL_FAST:gemini-3.5-flash-lite}
        quality: ${LLM_MODEL_QUALITY:gemini-3.5-flash-lite}
    - name: groq
      base-url: ${LLM_GROQ_BASE_URL:https://api.groq.com/openai/v1}
      api-key: ${GROQ_API_KEY:}
      model:
        fast: ${LLM_GROQ_FAST:openai/gpt-oss-20b}
        quality: ${LLM_GROQ_QUALITY:openai/gpt-oss-120b}

app:
  timezone: Europe/Paris
  cors-origins: http://localhost:4200
  news:
    feeds:
      - https://www.lemonde.fr/rss/une.xml
      - https://www.lemonde.fr/rss/en_continu.xml
```

Avec deux fournisseurs configurés (15 RPM chacun), les appels alternent : le 1er part chez Google, le 2e chez Groq, le 3e chez Google, etc. Si un fournisseur renvoie une erreur (429, quota, timeout, modèle indisponible…), l'appel bascule immédiatement sur l'autre. L'erreur n'est remontée que si **les deux** échouent.

Sans aucune clé (`GEMINI_API_KEY` / `GROQ_API_KEY`), l'application reste pleinement fonctionnelle : chaque module bascule sur un contenu et des corrections locaux de qualité (catalogue de thèmes, correcteur à règles, feedback structuré).

### Frontend Configuration

The frontend uses a proxy configuration to forward `/api` requests to the backend. This is configured in `frontend/proxy.conf.json`.

## Development

### Backend Development

```bash
cd backend
mvn spring-boot:run
```

### Frontend Development

```bash
cd frontend
npm start
```

### Running Tests

**Backend:**
```bash
cd backend
mvn test
```

**Frontend:**
```bash
cd frontend
npm test
```

## Monitoring & Observability

A full observability stack (Prometheus, Grafana, Loki, Tempo, OpenTelemetry
Collector) is included. See **[monitoring/README.md](monitoring/README.md)**
for architecture, setup and query examples.

Quick start:

```bash
docker compose -f docker-compose.monitoring.yml up -d   # Grafana → http://localhost:3000
```

Backend metrics are exposed on the dedicated management port **8081**
(`/actuator/prometheus`), separate from the public app port 8080.
Distributed tracing uses the OpenTelemetry Java agent — drop the jar in
`backend/.otel/` or set `OTEL_JAVAAGENT` and `./run.sh` attaches it
automatically.

## Project Structure

```
french/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/frenchcoach/
│   │   │   │   ├── anki/
│   │   │   │   ├── chat/
│   │   │   │   ├── chunks/
│   │   │   │   ├── common/
│   │   │   │   ├── fluency/
│   │   │   │   ├── llm/
│   │   │   │   ├── news/
│   │   │   │   ├── register/
│   │   │   │   ├── theme/
│   │   │   │   ├── today/
│   │   │   │   ├── writing/
│   │   │   │   └── FrenchCoachApplication.java
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       └── application-test.yml
│   │   └── test/
│   │       └── java/com/frenchcoach/
│   ├── pom.xml
│   └── target/
├── frontend/
│   ├── src/
│   │   ├── app/
│   │   │   ├── core/
│   │   │   │   ├── api/
│   │   │   │   ├── models/
│   │   │   │   └── services/
│   │   │   ├── features/
│   │   │   │   ├── anki/
│   │   │   │   ├── chat/
│   │   │   │   ├── chunks/
│   │   │   │   ├── fluency/
│   │   │   │   ├── register/
│   │   │   │   ├── today/
│   │   │   │   └── writing/
│   │   │   ├── shared/
│   │   │   ├── app.ts
│   │   │   ├── app.routes.ts
│   │   │   └── app.config.ts
│   │   ├── public/
│   │   ├── index.html
│   │   └── main.ts
│   ├── package.json
│   ├── angular.json
│   └── proxy.conf.json
├── .gitignore
├── run.sh
└── README.md
```

## License

This project is for personal use.
