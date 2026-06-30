# Backend Architecture — AI Resume Tailor

## Overview

The backend is a Spring Boot 3.x / Java 21 service that exposes a REST API for
uploading a resume + job description, running a multi-agent AI pipeline to
optimize the resume, and persisting every version with its ATS/match scores.

It follows a layered, interface-driven architecture so individual pieces
(storage, AI provider, agents) can be swapped without touching callers.

```
controller  →  service (interface)  →  service.impl  →  repository  →  Postgres
                     │
                     └──→ service.agent (AI orchestration layer)
                                │
                                └──→ Spring AI ChatModel → OpenAI (swappable)
```

## Package Layout

```
com.resumetailor
├── ResumeTailorApplication      # Spring Boot entrypoint
├── config/                      # Security, JPA auditing, OpenAPI beans
├── controller/                  # REST controllers (thin — delegate to services)
├── domain/
│   ├── entity/                  # JPA entities (BaseEntity + 4 entities)
│   ├── dto/request/             # Inbound request DTOs (validated)
│   ├── dto/response/            # Outbound response DTOs
│   └── enums/                   # AgentType, ProcessingStatus
├── repository/                  # Spring Data JPA repositories
├── service/                     # Service interfaces
│   ├── impl/                    # Service implementations
│   └── agent/                   # AI agent implementations + orchestration contracts
├── exception/                   # Custom exceptions + @RestControllerAdvice handler
└── resources/
    ├── application.yml          # Externalized config (env-var driven)
    ├── db/migration/            # Flyway SQL migrations
    └── prompts/                 # (reserved) externalized prompt files
```

## Layers

### Controllers
`ResumeSessionController` and `ResumeVersionController` are thin — they validate
input (`@Valid`), delegate to a service interface, and wrap the result in
`ApiResponse<T>`. No business logic lives here.

### Services
- **`ResumeSessionService`** — CRUD for sessions, file upload orchestration,
  version history lookups.
- **`ResumeOrchestrationService`** — runs the AI agent pipeline for a session
  and persists the resulting `ResumeVersion` + `AgentResult` rows.
- **`FileParserService`** — extracts plain text from PDF (PDFBox) and DOCX
  (Apache POI).
- **`StorageService`** — abstracts file persistence (`LocalStorageServiceImpl`
  today; swappable for S3/GCS later without touching callers).
- **`PdfGenerationService`** — renders the optimized resume back to a
  downloadable PDF.

All services are defined as interfaces in `service/`, with concrete
implementations in `service/impl/`, injected via constructor (`@RequiredArgsConstructor`).
This keeps every service unit-testable behind a mock.

### AI Agent Layer (`service/agent`)

Each agent implements a single-purpose contract:

```java
public interface ResumeAgent<I, O> {
    O execute(I input);
    AgentType getAgentType();
}
```

`AbstractAiAgent<I, O>` provides the shared Spring AI `ChatClient` plumbing and
pulls its system prompt from the `prompt_templates` table (falling back to a
hardcoded default if no active template exists for that `AgentType`).

Current agents, run in sequence by `ResumeOrchestrationServiceImpl`:

| Order | Agent | Input | Output |
|---|---|---|---|
| 1 | `JobAnalyzerAgent` | raw JD text | structured `JobAnalysis` (required/preferred skills, seniority, responsibilities) |
| 2 | `ResumeRewriterAgent` | resume text + `JobAnalysis` + custom prompt | rewritten plain-text resume |
| 3 | `AtsScorerAgent` | rewritten resume + JD | ATS score, match score, reasoning, missing skills, suggestions |

Each agent call is wrapped in `runAgent(...)`, which times execution, catches
failures per-agent (so one agent failing doesn't abort the whole pipeline),
and persists an `AgentResult` row for traceability/debugging.

**Adding a new agent** (e.g. `CoverLetterAgent`, `LinkedInOptimizerAgent`):
1. Add a value to `AgentType` enum.
2. Implement `ResumeAgent<I, O>` (or extend `AbstractAiAgent`).
3. Inject it into `ResumeOrchestrationServiceImpl` (or a new orchestrator for
   a different pipeline) and call it via `runAgent(...)`.
4. Seed a prompt template row in a new Flyway migration.

No existing code needs to change — this is the extension point the system was
designed around.

### Persistence Model

```
ResumeSession 1───* ResumeVersion 1───* AgentResult
                                  └──── PromptTemplate (referenced by agent type, not FK)
```

- **`ResumeSession`** — one per upload: raw resume text, JD, custom prompt,
  current `ProcessingStatus`.
- **`ResumeVersion`** — one per optimization run; supports re-running
  optimization on the same session to compare versions (`versionNumber`
  auto-increments per session).
- **`AgentResult`** — audit trail per agent execution (success/failure,
  timing, output snapshot) — not surfaced in the UI by default but useful for
  debugging and future analytics.
- **`PromptTemplate`** — externalized, versioned prompts per `AgentType`,
  editable without redeploying (Phase 3 "Prompt Library" UI will manage these).

All entities extend `BaseEntity` (UUID PK, `createdAt`/`updatedAt` via JPA
auditing).

### Database Migrations
Flyway manages schema (`V1__init_schema.sql`) and seed data
(`V2__seed_prompt_templates.sql`). `ddl-auto: validate` in `application.yml`
ensures Hibernate never silently mutates schema — all changes go through a
new Flyway migration file.

### Exception Handling
`GlobalExceptionHandler` (`@RestControllerAdvice`) maps domain exceptions to
HTTP statuses:

| Exception | Status |
|---|---|
| `ResourceNotFoundException` | 404 |
| `ResumeProcessingException` | 422 |
| `IllegalStateException` | 409 |
| `MethodArgumentNotValidException` | 400 (field-level errors) |
| `MaxUploadSizeExceededException` | 413 |
| anything else | 500 |

Every response uses the `ApiResponse<T>` envelope (`success`, `message`,
`data`, `timestamp`) so the frontend has one shape to parse regardless of
endpoint.

### Security & CORS
Stateless (`SessionCreationPolicy.STATELESS`), CSRF disabled (pure REST API,
no cookies), `/api/v1/**` permitted without auth in Phase 1 — Phase 5 adds
real authentication. CORS origins are environment-configurable
(`app.cors.allowed-origins`).

### AI Provider Abstraction
The agent layer depends only on Spring AI's `ChatModel` interface, never on
OpenAI-specific classes. Swapping providers (Anthropic, Gemini, Ollama, Azure
OpenAI) is a `pom.xml` dependency swap + `application.yml` config change —
zero changes to agent or orchestration code.

## Request Flow (Happy Path)

```
1. POST /api/v1/sessions (multipart: file + JSON request)
   → FileParserService extracts text
   → StorageService persists the original file
   → ResumeSession saved with status=PENDING

2. POST /api/v1/sessions/{id}/optimize
   → ResumeOrchestrationService.optimize(sessionId)
       status → ANALYZING → JobAnalyzerAgent
       status → REWRITING → ResumeRewriterAgent
       status → SCORING   → AtsScorerAgent
       → ResumeVersion + AgentResult rows persisted
       → PdfGenerationService renders + StorageService stores PDF
       status → COMPLETED
   → OptimizationResult returned to client

3. GET /api/v1/sessions/{id}            — poll status / fetch session
4. GET /api/v1/sessions/{id}/versions   — version history
5. GET /api/v1/versions/{id}/pdf        — download generated PDF
```

## Testing Strategy
- **Unit tests** (`src/test/.../service`) mock repositories/services via
  Mockito — see `ResumeSessionServiceTest`.
- **`application-test.yml`** swaps Postgres for in-memory H2 and disables
  Flyway, so service-layer tests don't need Docker.
- Integration tests (controller + real DB) belong in
  `src/test/.../integration` (scaffolded, ready for Phase 2 expansion).

## Configuration
All runtime config is externalized via environment variables (see root
`.env.example`) — no hardcoded secrets, hosts, or prompts. Key variables:

| Variable | Purpose |
|---|---|
| `OPENAI_API_KEY` | Spring AI OpenAI credential |
| `AI_MODEL`, `AI_TEMPERATURE`, `AI_MAX_TOKENS` | Model tuning |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Postgres connection |
| `UPLOAD_DIR` | Local file storage root |
| `CORS_ORIGINS` | Allowed frontend origins |
| `SERVER_PORT`, `LOG_LEVEL` | Runtime tuning |
