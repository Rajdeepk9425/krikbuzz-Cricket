# Krikbuzz Live — Architecture

**Krikbuzz Live** is a live cricket match centre with AI features, built for the India AI Open Round 2. It delivers real-time ball-by-ball updates, fan predictions, community chat, grounded AI commentary and an "Ask the match" assistant — all around an always-live demo match.

---

## 1. System Overview

Krikbuzz is a **three-tier, containerised web application**:

```
                         ┌─────────────────────────────────────────────┐
                         │                 Browser (SPA)                │
                         │  React 19 + TS + Vite + Tailwind             │
                         │  react-router · zustand · recharts · axios  │
                         └───────────────┬─────────────────────────────┘
                                         │  HTTPS
                                         ▼
                         ┌─────────────────────────────────────────────┐
                         │        Frontend Container (nginx)           │
                         │  • Serves the built React SPA               │
                         │  • Reverse-proxies /api → backend          │
                         │  • Reverse-proxies /ws  → backend (WS)     │
                         └───────────────┬─────────────────────────────┘
                                         │  proxy
                                         ▼
                         ┌─────────────────────────────────────────────┐
                         │       Backend Container (Spring Boot)       │
                         │  REST API · WebSocket · JWT auth · AI      │
                         │  Demo simulator · Flyway migrations        │
                         └───────────────┬─────────────────────────────┘
                                         │  JDBC
                                         ▼
                         ┌─────────────────────────────────────────────┐
                         │     Database Container (PostgreSQL 16)      │
                         │  users · matches · innings · balls         │
                         │  predictions · chat_messages · ai_outputs  │
                         │  leaderboard_entries · match_sequences      │
                         └─────────────────────────────────────────────┘
```

All three tiers run as containers orchestrated by **Docker Compose** (`docker-compose.yml`).

---

## 2. Technology Stack

| Layer        | Technology                                   | Notes                                      |
|--------------|----------------------------------------------|--------------------------------------------|
| **Frontend** | React 19, TypeScript 5.7, Vite 6             | SPA with client-side routing               |
|              | Tailwind CSS 3.4, lucide-react, recharts     | Ink/pitch design system                    |
|              | zustand, axios, react-router 7               | State + HTTP + routing                     |
| **Backend**  | Java 21, Spring Boot 3.5.6                   | Core application framework                 |
|              | Spring Web, WebSocket, Security, Validation, Data JPA | Web + realtime + auth + persistence |
|              | Flyway, PostgreSQL 16                        | Schema migrations + database               |
|              | jjwt 0.12.6, springdoc-openapi 2.8.6, Lombok| JWT + API docs + boilerplate reduction      |
| **AI**       | Provider abstraction (Gemini / OpenRouter / fallback) | Deterministic fallback when no key |
| **Infra**    | Docker, Docker Compose, nginx                | Containerised deployment + reverse proxy   |

---

## 3. Backend Architecture

The backend is a Spring Boot 3.5.6 application packaged as a single fat jar. Packages are organised by feature:

```
com.krikbuzz
├── KrikbuzzApplication.java     # Spring Boot entry point
├── common/                      # Shared exceptions + GlobalExceptionHandler
│   ├── BadRequestException
│   ├── ConflictException
│   ├── NotFoundException
│   ├── RateLimitException
│   ├── ModerationBlockedException
│   ├── ApiError
│   └── GlobalExceptionHandler   # Maps exceptions → HTTP status + JSON
├── auth/                        # JWT authentication & authorisation
│   ├── AuthController           # POST /api/auth/signup, /login, GET /me
│   ├── AuthService              # User creation, login, JWT issuance
│   ├── AuthDtos                 # Request/response records
│   ├── AuthRateLimiter          # Login/signup brute-force protection
│   ├── JwtService               # Token generation + validation
│   └── JwtAuthFilter            # Spring Security filter (token → principal)
├── config/                      # Spring configuration & bootstrap
│   ├── SecurityConfig           # Role-based access (FAN / ADMIN)
│   ├── WebSocketConfig          # Registers the /ws endpoint + auth interceptor
│   ├── AppConfig                # Async AI executor
│   ├── OpenApiConfig            # Swagger/OpenAPI setup
│   └── DataSeeder               # Seeds demo match + admin user on startup
├── match/                       # Match lifecycle & scoreboard
│   ├── Match, Innings           # JPA entities
│   ├── MatchRepository, InningsRepository
│   ├── MatchService             # Summary, create, scoreboard snapshot
│   ├── MatchController          # GET/POST /api/matches
│   └── MatchDtos
├── ball/                        # Ball-by-ball engine
│   ├── Ball, MatchSequence      # JPA entities (unique match+seq)
│   ├── BallRepository, MatchSequenceRepository
│   ├── ScoreCalculator          # Run rate, over tracking, fall of wickets
│   ├── ExtraType                # WIDE, NO_BALL, BYE, LEG_BYE
│   ├── BallService              # Record deliveries, lock prediction overs
│   ├── BallController          # GET /api/matches/{id}/balls?since=
│   └── BallDtos
├── realtime/                    # WebSocket realtime layer
│   ├── KrikbuzzWebSocketHandler # Replay-before-live, broadcasts events
│   └── (events: ball, match, ready, prediction, over_scored, commentary, chat)
├── prediction/                  # Prediction system & leaderboard
│   ├── Prediction               # JPA entity
│   ├── Bucket                   # 0-5 / 6-10 / 11+ mapping + scoring
│   ├── PredictionService        # Submit, lock, score, leaderboard
│   ├── PredictionController     # GET/POST /api/matches/{id}/predictions
│   └── LeaderboardEntry (entity + service)
├── chat/                        # Fan chat with moderation & rate limits
│   ├── ChatMessage              # JPA entity
│   ├── ChatRateLimiter          # 5 messages / 10 seconds per user+match
│   ├── ModerationService        # AI-assisted + keyword fallback moderation
│   ├── ChatService, ChatController
│   └── ChatDtos
├── ai/                          # AI features
│   ├── AiProvider (interface)  # Fallback / Gemini / OpenRouter
│   ├── AiService               # Provider selection + graceful fallback
│   ├── CommentaryService       # Async AI commentary per ball
│   ├── MatchQaService          # Grounded "Ask the match" answers
│   ├── AskController           # POST /api/matches/{id}/ask
│   ├── ModerationService       # (shared with chat)
│   ├── AiOutput, AiOutputRepository
│   └── providers/               # FallbackAiProvider, GeminiAiProvider, OpenRouterAiProvider
├── simulator/                   # Demo match simulator
│   ├── DemoSimulator            # Weighted deliveries, innings swap, 120-ball cap
│   └── SimulationController     # POST /api/matches/{id}/simulate, status
├── health/                      # Health endpoint
│   └── HealthController         # GET /api/health (DB, WebSocket, AI status)
└── admin/                       # Admin dashboard endpoints
    ├── AdminService
    └── AdminController          # GET /api/admin/stats
```

### 3.1 Realtime Design (WebSocket)

The WebSocket layer implements **replay-before-live**:

1. The client connects to `ws://host/ws?matchId={id}&since={seq}`.
2. The server replays all events with `seq > since` **before** entering live mode.
3. The server then pushes new events as they occur.

**Event types:** `ball`, `match`, `ready`, `prediction`, `over_scored`, `commentary`, `chat`, plus `ping`/`pong` keep-alive.

**Authentication:** the JWT is accepted from either the `Authorization` header or a `?token=` query parameter (query param is used by browser WebSocket clients that cannot set custom headers).

**Frontend reliability:** the `MatchSocket` client (`frontend/src/api/ws.ts`) reconnects with exponential backoff (1s → 10s cap). If a `seq` gap is detected on reconnect, it triggers a REST replay via `GET /api/matches/{id}/balls?since={seq}` to recover missed deliveries.

### 3.2 Prediction Scoring

- **Buckets:** `0-5`, `6-10`, `11+` runs per over.
- **Scoring:** exact bucket = **10 points**, adjacent bucket = **3 points**, otherwise 0.
- **Locking:** one prediction per fan per over. A prediction locks when the **first legal delivery** of the over is bowled (wired into `BallService.recordBall` → `PredictionService.lockOver`).
- **Leaderboard:** sorted by total points → correct count → user name; accuracy = correct / total.

### 3.3 AI Design

- **Provider abstraction:** `AiProvider` interface with three implementations — `GeminiAiProvider`, `OpenRouterAiProvider`, and a deterministic `FallbackAiProvider`.
- **Graceful degradation:** `AiService` falls back to `FallbackAiProvider` on any exception (missing key, network error, timeout), so the app never breaks without an AI key.
- **Commentary:** generated asynchronously on a dedicated `aiExecutor` after each ball, pushed over WebSocket.
- **Ask-the-match:** `MatchQaService` builds a **facts map** from stored match data and feeds it to the model. Questions outside match data are refused ("cannot answer that from the match data").
- **Moderation:** chat messages pass through AI moderation with a ~800ms timeout and a conservative abuse-word fallback; blocked messages return HTTP 422.

### 3.4 Demo Simulator

A self-contained match engine (`DemoSimulator`, match id `demo`) keeps a match permanently live for demo purposes:

- Weighted deliveries: 0/1/2/3/4/6 runs, with WIDE (~9%), NO_BALL (~5%), wicket (~5%).
- Innings swap with target = previous innings total + 1.
- Caps at 120 legal balls or 10 wickets per innings.
- Auto-starts on application startup when enabled (default 2500ms interval, ≥1 ball per 3s per the SRS).
- Admin-controlled via `POST /api/matches/{id}/simulate` (start/stop).

### 3.5 Security

- **JWT authentication** with FAN/ADMIN roles (Spring Security).
- **Role-based access:** only ADMIN can create matches and control the simulator.
- **Rate limiting:** auth endpoints (brute-force protection) and chat (5 msgs / 10s).
- **CORS** configurable via `CORS_ALLOWED_ORIGINS`.
- Backend container runs as a **non-root user**.

---

## 4. Database Schema

Managed by **Flyway** (`backend/src/main/resources/db/migration/V1__initial_schema.sql`), applied on backend startup.

| Table                   | Purpose                                                                 |
|-------------------------|-------------------------------------------------------------------------|
| `users`                 | Auth users (name, email, role FAN/ADMIN, password hash, createdAt)      |
| `matches`               | Matches (seeded always-live `demo`)                                     |
| `innings`               | Per-innings score (runs, wickets, overs, target, status)               |
| `match_sequences`       | Per-match seq counter for ordering events                               |
| `balls`                 | Ball-by-ball records (unique `(match_id, seq)`)                        |
| `predictions`           | Fan predictions (bucket, over, points, status PENDING/LOCKED/SCORED)   |
| `chat_messages`         | Fan chat messages with moderation status                                |
| `ai_outputs`            | Cached AI outputs (commentary, Q&A)                                    |
| `leaderboard_entries`   | Aggregated prediction standings per user                                |

---

## 5. API Contract

All endpoints under `/api`, authenticated via `Authorization: Bearer <jwt>` where required.

| Method | Path                                | Auth   | Description                          |
|--------|-------------------------------------|--------|--------------------------------------|
| GET    | `/api/health`                       | —      | Health check (DB, WS, AI)            |
| POST   | `/api/auth/signup`                  | —      | Register (name, email, password)     |
| POST   | `/api/auth/login`                   | —      | Login → JWT + user                   |
| GET    | `/api/auth/me`                      | JWT    | Current user                         |
| GET    | `/api/matches`                      | JWT    | List matches (summary list)          |
| POST   | `/api/matches`                      | ADMIN  | Create a match                       |
| GET    | `/api/matches/{id}`                 | JWT    | Match detail + scoreboard snapshot   |
| GET    | `/api/matches/{id}/balls?since=seq` | JWT    | Ball replay/history                  |
| POST   | `/api/matches/{id}/simulate`        | ADMIN  | Start/stop the simulator             |
| GET    | `/api/matches/{id}/simulator/status`| JWT    | Simulator status                     |
| POST   | `/api/matches/{id}/ask`             | JWT    | Ask-the-match (grounded Q&A)         |
| POST   | `/api/matches/{id}/predictions`     | JWT    | Submit a prediction                  |
| GET    | `/api/matches/{id}/predictions`     | JWT    | Your predictions + state             |
| GET    | `/api/matches/{id}/predictions/state` | JWT  | Prediction state (next over, points) |
| POST   | `/api/matches/{id}/chat`            | JWT    | Send a chat message                  |
| GET    | `/api/matches/{id}/chat?limit=`     | JWT    | Chat history                         |
| GET    | `/api/matches/{id}/leaderboard`     | JWT    | Match leaderboard                    |
| GET    | `/api/admin/stats`                  | ADMIN  | Aggregate admin stats                |
| WS     | `/ws?matchId={id}&since={seq}`      | JWT    | Realtime events (replay-before-live) |

API docs are available at `/swagger-ui.html` when the backend is running.

---

## 6. Frontend Architecture

A **Vite + React 19 SPA** with client-side routing (react-router 7).

```
frontend/src
├── main.tsx                # App bootstrap + router
├── App.tsx                 # Route table + RequireAuth guard
├── index.css               # Tailwind + component classes (ink/pitch theme)
├── types.ts                # All API DTOs (mirrors backend records)
├── api/
│   ├── client.ts           # axios instance (Bearer interceptor, 401 → login)
│   │                       # + authApi, matchApi, ballApi, predictionApi,
│   │                       #   chatApi, askApi, simulatorApi, adminApi
│   └── ws.ts               # MatchSocket class (reconnect + backoff)
├── store/
│   └── auth.ts             # zustand store (token + user, localStorage persist)
├── hooks/
│   └── useMatchSocket.ts   # REST-seed + WS, dedupe by seq, gap-recovery
├── components/
│   ├── Layout.tsx          # Header nav + mobile bottom nav
│   └── ui.tsx              # Card, SectionTitle, LiveBadge, Stat, etc.
└── pages/
    ├── Login.tsx           # Tabbed login/signup
    ├── Home.tsx            # Live-match hero, latest balls, Top Fans, stats
    ├── Matches.tsx         # Live / Upcoming / Completed tabs
    ├── MatchCentre.tsx     # 8 tabs: Overview, Scorecard, Ball-by-Ball,
    │                       # Commentary, Predictions, Leaderboard, Chat, Ask
    ├── Predict.tsx         # Dedicated prediction page
    ├── Leaderboard.tsx     # Leaderboard with top-3 podium
    ├── Chat.tsx            # Fan chat page
    ├── AskAi.tsx           # Ask-the-match page
    ├── Admin.tsx           # Admin dashboard (stats, simulator, health)
    ├── Profile.tsx         # User profile + global standing
    └── NotFound.tsx        # 404
```

### 6.1 State & Realtime

- **Auth state** (zustand) is persisted to `localStorage` (`krikbuzz.token`, `krikbuzz.user`).
- **Match realtime** (`useMatchSocket`) seeds ball history via REST, then subscribes to the WebSocket. It dedupes by `seq`, detects gaps on reconnect, and replays missed balls via REST.
- The axios client attaches the JWT and redirects to `/login` on 401.

### 6.2 Dev vs Production

- **Dev:** `npm run dev` starts Vite on `0.0.0.0:5173`. It proxies `/api` and `/ws` to the backend at `localhost:8080`, so the browser never calls the backend directly.
- **Production:** the Docker image builds the static bundle and serves it with **nginx**, which reverse-proxies `/api` and `/ws` to the backend container.

---

## 7. Deployment (Docker Compose)

The repository includes a complete containerised setup.

### 7.1 Files

| File                          | Purpose                                              |
|-------------------------------|------------------------------------------------------|
| `docker-compose.yml`          | Orchestrates db, backend, frontend                   |
| `docker/backend/Dockerfile`   | Multi-stage: Maven build → JRE runtime               |
| `docker/backend/.dockerignore`| Excludes target/, .git, etc. from build context      |
| `docker/frontend/Dockerfile`  | Multi-stage: Node build → nginx runtime              |
| `docker/frontend/nginx.conf`  | SPA serving + /api + /ws reverse-proxy               |
| `docker/frontend/.dockerignore`| Excludes node_modules/, dist/, etc.                 |
| `.env.example`                | Environment variable template                       |

### 7.2 Running

```bash
# 1. Configure environment (optional — sensible defaults work out of the box)
cp .env.example .env

# 2. Build and start all services
docker compose up --build -d

# 3. Verify
#    Frontend:  http://localhost:5173
#    Backend API: http://localhost:8080/api/health
#    Swagger:   http://localhost:8080/swagger-ui.html
```

### 7.3 Service Details

- **db** — `postgres:16-alpine`, persistent volume, health-checked (`pg_isready`). The backend waits for it to be healthy before starting.
- **backend** — built from `backend/` context using `docker/backend/Dockerfile`. Flyway applies the schema on startup. Exposes `8080`.
- **frontend** — built from `frontend/` context using `docker/frontend/Dockerfile`. nginx serves the SPA on port `80` (mapped to host `5173`) and proxies `/api` + `/ws` to the backend container.

### 7.4 Environment Variables

All configuration is environment-driven (see `.env.example`): database credentials, JWT secret, AI provider/key/model, simulator toggles, admin bootstrap credentials, and CORS origins.

---

## 8. Testing

The backend ships with a test suite runnable via `mvn test`:

| Test                              | Coverage                                           |
|----------------------------------|---------------------------------------------------|
| `ScoreCalculatorTest`            | Run-rate calculation, over tracking                |
| `BucketTest`                     | Bucket mapping, scoring (10/3/0), label parsing   |
| `ChatRateLimiterTest`            | 5-per-10s limit, per-user/match isolation         |
| `JwtServiceTest`                 | Token round-trip, invalid/foreign-key rejection   |
| `KrikbuzzApiIntegrationTest`     | End-to-end acceptance tests (AT-01..AT-13) via MockMvc |

Integration tests use an H2 in-memory database with Flyway and simulator disabled, and a test admin account (`admin@krikbuzz.test` / `Admin@Test123`).

The frontend is type-checked and built with `npm run build` (`tsc -b && vite build`).

---

## 9. Milestone Alignment (SRS)

| SRS Milestone | Delivered                                                    |
|---------------|--------------------------------------------------------------|
| **P0** Auth  | JWT signup/login, FAN/ADMIN roles, protected routes        |
| **P0** Match | Match listing/creation, scoreboard, ball-by-ball feed       |
| **P0** Ball  | Ball recording, `?since=` replay, prediction over-locking   |
| **P0** WS    | Replay-before-live WebSocket with all event types           |
| **P1** Predictions | Bucket prediction, scoring, leaderboard                  |
| **P1** Chat  | Rate-limited, AI-moderated fan chat                         |
| **P2** AI    | Grounded Ask-the-match, async commentary, provider fallback |
| **P3** Polish| Full SPA UI across all screens, admin dashboard, Docker deploy |
