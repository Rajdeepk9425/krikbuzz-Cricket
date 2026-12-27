# Krikbuzz Live

A live cricket match centre with AI — real-time ball-by-ball updates, fan predictions, community chat, grounded AI commentary, and an "Ask the match" assistant. Built for the India AI Open Round 2.

## Tech Stack

- **Backend:** Java 21 · Spring Boot 3.5.6 · PostgreSQL 16 · Flyway · WebSocket · JWT
- **Frontend:** React 19 · TypeScript 5.7 · Vite 6 · Tailwind CSS 3.4 · zustand · recharts
- **Infra:** Docker · Docker Compose · nginx

## Quick Start (Docker Compose)

The fastest way to run the full stack:

```bash
cp .env.example .env        # optional — defaults work out of the box
docker compose up --build -d
```

Then open:

| Service   | URL                                    |
|-----------|---------------------------------------|
| Frontend  | http://localhost:5173                 |
| API       | http://localhost:8080/api/health      |
| Swagger   | http://localhost:8080/swagger-ui.html |

The demo match (id `demo`) is always live and simulated automatically. Log in with the admin account from `.env` (default `admin@krikbuzz.local` / `Admin@123456`).

## Local Development

**Backend** (needs Java 21 + Maven + PostgreSQL):
```bash
cd backend
mvn spring-boot:run
```

**Frontend** (needs Node 22+):
```bash
cd frontend
npm install
npm run dev      # http://localhost:5173, proxies /api + /ws to :8080
```

## Architecture

See **[architecture.md](architecture.md)** for the full system design — components, data flow, API contract, database schema, deployment, and SRS milestone alignment.

## Tests

```bash
# Backend (unit + integration, uses in-memory H2)
cd backend && mvn test

# Frontend (type-check + production build)
cd frontend && npm run build
```

## Project Structure

```
.
├── backend/                  # Spring Boot API + WebSocket + AI
├── frontend/                 # React SPA
├── docker/                   # Container build files (Dockerfiles)
│   ├── backend/Dockerfile
│   └── frontend/Dockerfile
├── docker-compose.yml        # Full-stack orchestration
├── .env.example              # Environment variable template
├── architecture.md           # System architecture document
└── .github/workflows/ci.yml  # CI toolchain probe
```
