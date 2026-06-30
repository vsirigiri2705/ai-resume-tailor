# AI Resume Tailor

A multi-agent AI platform that tailors a candidate's resume to a specific job
description — parsing the resume, analyzing the job posting, rewriting the
resume for ATS/keyword alignment, and scoring the result — built as a
Spring Boot (Java 21) backend + React/TypeScript frontend.

See [DESIGN.md](DESIGN.md) for the system design rationale,
[backend/ARCHITECTURE.md](backend/ARCHITECTURE.md) for the backend layering,
and [frontend/ARCHITECTURE.md](frontend/ARCHITECTURE.md) for the frontend
structure.

## Tech Stack

- **Backend**: Spring Boot 3, Java 21, Spring AI, Spring Security, Spring
  Data JPA, PostgreSQL, Flyway, PDFBox, Apache POI, springdoc-openapi
- **Frontend**: React 19 + TypeScript, MUI v9, React Query, Zustand, React
  Hook Form, Monaco Editor, Framer Motion, Axios

## Prerequisites

- Java 21+ and the Maven wrapper (bundled — no local Maven install needed)
- Node.js 18+ and npm
- Docker (for Postgres, or to run the whole stack in containers)
- An OpenAI API key (or another Spring AI–supported provider, see
  `backend/ARCHITECTURE.md` § AI Provider Abstraction)

## Running the Application

### 1. Configure environment variables

```bash
cp .env.example .env
```

Edit `.env` and set at minimum `OPENAI_API_KEY`. The other defaults
(`DB_URL`, `CORS_ORIGINS`, `REACT_APP_API_URL`, etc.) work as-is for local
development.

### Option A — Local dev (Postgres in Docker, backend/frontend on host)

This gives the fastest reload loop for active development.

```bash
# 1. Start Postgres only
make db
# (equivalent to: docker-compose up -d postgres)

# 2. Run the backend (reads .env via your shell, or export OPENAI_API_KEY manually)
export OPENAI_API_KEY=sk-...
make backend
# (equivalent to: cd backend && ./mvnw spring-boot:run)

# 3. In a separate terminal, run the frontend
cd frontend
cp .env.example .env.local   # sets REACT_APP_API_URL=http://localhost:8080
npm install
make frontend
# (equivalent to: cd frontend && npm start)
```

Or start Postgres + backend + frontend together in one command:

```bash
make dev
```

The frontend will be available at **http://localhost:3000**, the backend
API at **http://localhost:8080**.

### Option B — Full stack via Docker Compose

Builds and runs Postgres, the backend, and the frontend together — no local
Java/Node toolchain required.

```bash
export OPENAI_API_KEY=sk-...
docker-compose up --build
# (equivalent to: make docker-up)
```

- Frontend: **http://localhost:3000**
- Backend API: **http://localhost:8080**
- Postgres: **localhost:5432** (`resume_tailor` / `postgres` / `postgres`)

### API Documentation

Once the backend is running, the interactive OpenAPI/Swagger contract is at:

```
http://localhost:8080/swagger-ui.html
```

### Running Tests

```bash
make test-backend    # cd backend && ./mvnw test
make test-frontend   # cd frontend && npm test -- --watchAll=false
```

### Cleaning Up

```bash
make clean   # stops/removes docker-compose volumes, cleans build artifacts
```

## Project Structure

```
ai-resume-tailor/
├── backend/      Spring Boot API (see backend/ARCHITECTURE.md)
├── frontend/     React SPA (see frontend/ARCHITECTURE.md)
├── docker-compose.yml
├── Makefile
├── DESIGN.md
└── .env.example
```

## Roadmap

- **Phase 1** ✅ Project scaffolding, dashboard, resume upload
- **Phase 2** ✅ Resume parsing, JD analysis, AI rewriting, ATS scoring
- **Phase 3** — PDF/DOCX export, version history UI, prompt library
- **Phase 4** — Cover letter generation, interview prep, LinkedIn optimizer
- **Phase 5** — Authentication, cloud storage, job tracker, analytics

See [DESIGN.md](DESIGN.md) § Core Design Decisions for why the
multi-agent/externalized-prompt architecture supports these phases without
rework.
