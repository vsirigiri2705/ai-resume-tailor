# Design Document — AI Resume Tailor

## 1. Problem Statement

Candidates applying to multiple roles need a resume tailored to each job
description — matching keywords, reordering relevant experience, and passing
ATS (Applicant Tracking System) keyword filters — without manually rewriting
the resume for every application or risking factual drift from their actual
experience.

## 2. Goals

- Accept a resume (PDF/DOCX) and a job description, and produce an
  ATS-optimized rewrite that preserves factual accuracy.
- Surface *why* the AI made each change (reasoning), not just the output.
- Score the result (ATS compatibility + job match) so the candidate knows
  whether it's actually better.
- Keep every version, so a candidate can compare iterations or revert.
- Be architected so unrelated future features (cover letters, LinkedIn
  rewriting, interview prep, job tracking) slot in without refactoring the
  core.

### Non-Goals (Phase 1)
- Authentication / multi-tenant user accounts (Phase 5).
- Fabricating experience the candidate doesn't have — every agent prompt
  explicitly forbids this.
- Real-time collaborative editing of the resume.

## 3. High-Level Architecture

```
┌─────────────────┐        REST/JSON         ┌──────────────────────┐
│   React SPA      │ ───────────────────────▶ │   Spring Boot API     │
│ (TypeScript/MUI)  │ ◀─────────────────────── │   (Java 21)            │
└─────────────────┘                           └──────────┬───────────┘
                                                            │
                                              ┌─────────────┼─────────────┐
                                              ▼             ▼             ▼
                                        PostgreSQL    Spring AI      Local/S3
                                        (sessions,    (ChatModel →    file
                                         versions,     OpenAI today)  storage
                                         prompts)
```

See [backend/ARCHITECTURE.md](backend/ARCHITECTURE.md) and
[frontend/ARCHITECTURE.md](frontend/ARCHITECTURE.md) for the detailed
breakdown of each tier.

## 4. Core Design Decisions

### 4.1 Multi-agent pipeline, not a single mega-prompt
Rather than one prompt that does "analyze + rewrite + score," the work is
split into three single-purpose agents (`JobAnalyzerAgent` →
`ResumeRewriterAgent` → `AtsScorerAgent`), each implementing a common
`ResumeAgent<I, O>` interface and chained by `ResumeOrchestrationService`.

**Why:**
- Each agent has a focused prompt, which is more reliable than one prompt
  juggling multiple responsibilities.
- Agents can be tested, scored, and iterated on independently.
- New capabilities (cover letter generation, LinkedIn rewriting) are new
  agents plugged into the same interface — no changes to existing agents or
  the controller layer.
- Partial failure is recoverable: if the scorer agent fails, the rewritten
  resume is still returned and persisted; only that agent's `AgentResult`
  row is marked failed.

### 4.2 Externalized, versioned prompts
Prompts live in the `prompt_templates` table (seeded via Flyway), not as
string literals in agent classes. `AbstractAiAgent.getSystemPrompt()` looks
up the active template for the agent's type, falling back to a hardcoded
default if none exists.

**Why:** Prompt tuning is a near-constant activity in LLM products. Forcing a
redeploy for every prompt tweak is unnecessary friction. This also sets up
Phase 3's "Prompt Library" UI — managing prompts becomes a CRUD screen
against an existing table, not new backend work.

### 4.3 Provider-agnostic AI layer
Agents depend on Spring AI's `ChatModel` abstraction, never on
`OpenAiChatModel` or any OpenAI-specific type. Switching to Anthropic,
Gemini, Azure OpenAI, or a local Ollama model is a Maven dependency swap +
`application.yml` change.

**Why:** explicitly required — "the architecture must allow future
replacement" with other model providers. Coupling agent logic to one
vendor's SDK would make that swap expensive.

### 4.4 Versioned resume outputs, not in-place overwrite
Every optimization run creates a new `ResumeVersion` row (auto-incrementing
`versionNumber` per session) rather than overwriting the previous result.

**Why:** candidates iterate — they re-run with a different custom prompt, or
re-optimize after editing the JD. Comparing versions (and eventually
diffing them) requires keeping history, not just the latest state.

### 4.5 Status machine on the session, with polling instead of websockets
`ResumeSession.status` moves through `PENDING → ANALYZING → REWRITING →
SCORING → COMPLETED` (or `FAILED`). The frontend polls `GET
/sessions/{id}` every 3 seconds via React Query's `refetchInterval`, stopping
automatically once status is terminal.

**Why:** the full pipeline takes 30-60 seconds (three sequential LLM calls).
A websocket/SSE channel would be more "real-time" but adds infrastructure
complexity (connection management, reconnection logic) that isn't justified
at this stage — polling is simple, stateless, and good enough at this
latency. This is an explicit tradeoff to revisit if the pipeline grows
agents (more steps = more value from granular progress events).

### 4.6 DTOs at every boundary, never leaking entities
Controllers return `SessionResponse`/`OptimizationResult`/etc., never JPA
entities directly (with the one current exception —
`ResumeVersionController.getVersion` — flagged as tech debt to fix before
Phase 2 ships publicly). Request payloads are validated DTOs
(`CreateSessionRequest`) with Bean Validation annotations, not raw maps.

**Why:** decouples the wire format from persistence schema — the DB can
evolve (e.g., splitting `ResumeSession` for normalization) without breaking
API consumers, and prevents accidental over-exposure of internal fields.

### 4.7 Separation of server-state and client-state on the frontend
React Query owns anything that originates from the backend (sessions,
versions, results) — it handles caching, polling, and invalidation. Zustand
owns purely client-side UI state (which session is "active" in the
dashboard). They are never merged into one store.

**Why:** conflating the two leads to stale-cache bugs (manually
synchronizing a global store with server reality) or prop-drilling pain (no
global store at all). Keeping them separate means each tool does only what
it's good at.

## 5. Data Model

```
ResumeSession (1) ──────< (*) ResumeVersion (1) ──────< (*) AgentResult
   id, status,                  id, versionNumber,           id, agentType,
   rawResumeText,                optimizedContent,            inputData/outputData,
   jobDescription,                atsScore, matchScore,        success, timing
   jobTitle, companyName,         reasoning, pdfPath
   customPrompt

PromptTemplate (independent, referenced by AgentType — not FK)
   id, name, agentType, templateContent, version, active
```

Full SQL in
[backend/src/main/resources/db/migration/V1__init_schema.sql](backend/src/main/resources/db/migration/V1__init_schema.sql).

## 6. API Surface (Phase 1)

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/v1/sessions` | Upload resume + JD, create a session |
| `POST` | `/api/v1/sessions/{id}/optimize` | Run the AI pipeline |
| `GET` | `/api/v1/sessions/{id}` | Fetch session (used for status polling) |
| `GET` | `/api/v1/sessions` | Paginated session list |
| `GET` | `/api/v1/sessions/{id}/versions` | Version history |
| `DELETE` | `/api/v1/sessions/{id}` | Delete a session + its files |
| `GET` | `/api/v1/versions/{id}` | Full version detail incl. agent results |
| `GET` | `/api/v1/versions/{id}/pdf` | Download generated PDF |

Full interactive contract at `/swagger-ui.html` when the backend is running.

## 7. Security Posture (Phase 1)

No authentication yet — `/api/v1/**` is open, CORS-restricted to the
configured frontend origin(s). This is intentional for Phase 1 (single-user,
local-first usage) and explicitly deferred to Phase 5, at which point:
- Sessions will be scoped to an authenticated user (FK on `ResumeSession`).
- File storage will move from local disk to a cloud bucket with per-user
  prefixes.
- Rate limiting will be added in front of the optimize endpoint (LLM calls
  are the expensive resource here).

## 8. Known Tradeoffs / Tech Debt

- `ResumeVersionController.getVersion` returns the JPA entity directly
  instead of a DTO — flagged for cleanup, not yet causing harm since the
  entity has no sensitive fields, but breaks the "DTOs at every boundary"
  principle above.
- Local disk storage (`LocalStorageServiceImpl`) won't survive container
  restarts in a real deployment — fine for local dev, must move to S3/GCS
  before any multi-instance or cloud deployment (the `StorageService`
  interface already isolates this swap).
- No retry/backoff around LLM calls — a transient OpenAI error fails that
  agent for the run. Acceptable for Phase 1; worth adding once usage volume
  justifies the complexity.

## 9. Roadmap Alignment

This document covers Phase 1 (upload, orchestration, dashboard) and Phase 2
(parsing, matching, rewriting, ATS scoring) as implemented. See the root
[README.md](README.md) for the full phase breakdown (cover letters, LinkedIn
optimizer, portfolio generator, job tracker, mock interview agent, auth,
analytics) and confirmation that the agent-interface + externalized-prompt
design supports each without architectural rework.
