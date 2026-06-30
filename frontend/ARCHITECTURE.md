# Frontend Architecture — AI Resume Tailor

## Overview

The frontend is a React 19 + TypeScript single-page app (bootstrapped with
Create React App) that drives the resume upload → optimize → review workflow
against the Spring Boot backend. It favors small, composable pieces: typed
API calls, a single global store for cross-page session state, and React
Query for server-state caching/polling.

```
pages/  (route-level screens)
   │
   ├── components/  (reusable UI building blocks)
   ├── store/       (Zustand — client-side UI state)
   ├── api/         (typed Axios calls — server state, used via React Query)
   └── types/       (shared TypeScript contracts mirroring backend DTOs)
```

## Package Layout

```
frontend/src
├── App.tsx                  # Router + providers (Theme, QueryClient)
├── api/
│   ├── client.ts             # Axios instance, base URL, error normalization
│   └── sessions.ts           # Typed REST calls (createSession, optimize, etc.)
├── components/
│   ├── layout/AppLayout.tsx  # Sidebar nav + responsive drawer shell
│   ├── upload/ResumeUploadForm.tsx     # Drag-drop upload + JD form
│   ├── results/OptimizationResultPanel.tsx  # Tabbed results (resume/reasoning/suggestions/JD analysis)
│   └── sessions/SessionCard.tsx        # Session list item
├── pages/
│   ├── Dashboard.tsx          # Stats + session list + latest result summary
│   ├── NewSession.tsx         # Upload + optimize flow
│   ├── SessionDetail.tsx      # Full session view, version tabs, re-optimize
│   └── History.tsx            # Tabular session history
├── store/sessionStore.ts      # Zustand store — active session, optimization result
├── theme/index.ts              # MUI v9 dark theme
└── types/index.ts              # Session, OptimizationResult, JobAnalysis, etc.
```

## State Management — Two Kinds of State, Two Tools

This app deliberately separates **server state** from **client/UI state**
rather than putting everything in one store:

| State | Tool | Why |
|---|---|---|
| Sessions, versions, optimization results (anything that lives in Postgres) | **React Query** (`@tanstack/react-query`) | Caching, background refetch, polling (`refetchInterval`) while a session is processing, automatic invalidation after mutations |
| "Which session is currently selected," "is an optimization in flight" | **Zustand** (`useSessionStore`) | Lightweight, no boilerplate, doesn't need the request/cache machinery React Query brings |

`useSessionStore` holds: `sessions`, `activeSession`, `optimizationResult`,
`isOptimizing`. Pages read/write it directly — no prop drilling between
`Dashboard` → `SessionCard` → `SessionDetail`.

Forms (`ResumeUploadForm`) use **React Hook Form** (`useForm` + `Controller`)
for local, uncontrolled-by-default form state — kept separate from both of
the above since form state is ephemeral and component-local.

## API Layer

`api/client.ts` configures a single Axios instance:
- Base URL from `REACT_APP_API_URL` (env-configurable, defaults to
  `http://localhost:8080`).
- A response interceptor normalizes backend errors: every failure becomes a
  plain `Error` with the backend's `ApiResponse.message`, so calling code
  never has to reach into `error.response.data.message` manually.

`api/sessions.ts` wraps each backend endpoint in a typed function
(`createSession`, `runOptimization`, `getSession`, `listSessions`,
`getVersionHistory`, `deleteSession`). Multipart upload (`createSession`)
builds a `FormData` with the file plus a JSON blob for the request DTO,
matching the backend's `@RequestPart` controller signature exactly.

Components never call Axios directly — they call these functions through
React Query hooks (`useQuery`/`useMutation`), keeping the data-fetching
contract in one place and easy to mock in tests.

## Routing

`react-router-dom` v6, four routes mounted inside `AppLayout`:

| Path | Page | Purpose |
|---|---|---|
| `/` | `Dashboard` | Stats, recent sessions, latest result preview |
| `/new` | `NewSession` | Upload resume + JD, trigger optimization |
| `/session/:sessionId` | `SessionDetail` | Full result view, version history, re-optimize |
| `/history` | `History` | Tabular view of all sessions |

`AppLayout` renders a persistent sidebar (collapses to a drawer + AppBar on
mobile via `useMediaQuery`) so navigation state survives route changes.

## Key UX Flows

### Upload → Optimize (`NewSession` → `ResumeUploadForm`)
1. Drag-drop or click to select a PDF/DOCX (client-side extension check).
2. React Hook Form validates job description (min length) before submit.
3. On submit: `createSession()` → `runOptimization()` chained sequentially,
   with a loading state per step shown via `LinearProgress` + status text.
4. Result is pushed into `useSessionStore` and the user is routed to
   `/session/:id`.

### Live Status Polling (`SessionDetail`)
`useQuery` for the session uses a dynamic `refetchInterval`: polls every 3s
**only** while `session.status` is not `COMPLETED`/`FAILED`, then stops
automatically — avoids hammering the backend once processing finishes.

### Results Display (`OptimizationResultPanel`)
Tabbed view built on MUI `Tabs`:
1. **Optimized Resume** — rendered in a read-only Monaco editor (syntax-free,
   plain text) with a one-click `.txt` download.
2. **AI Reasoning** — the ATS scorer agent's explanation, verbatim.
3. **Suggestions** — actionable improvement list.
4. **Job Analysis** — structured breakdown of the JD (skills, seniority,
   responsibilities) when available.

Two `ScoreRing` components (circular progress + center label) visualize ATS
score and job-match score with color thresholds (green ≥80, amber ≥60, red
below).

## Styling & Theme

MUI v9 with a single centralized dark theme (`theme/index.ts`) — indigo
primary, cyan secondary, slate background. All components consume theme
tokens via `sx` props rather than hardcoded colors, so a future light-mode
toggle only touches `theme/index.ts`.

**MUI v9 note:** this version removed several v5-era convenience props
(`Grid item`, `Typography fontWeight`, `ListItemText primaryTypographyProps`,
`Box textAlign`). All such styling now goes through `sx`, and `Grid` uses the
new `size={{ xs, md }}` API instead of `item xs md`. Keep this in mind when
adding new MUI components — `npx tsc --noEmit` will catch any old-API usage
immediately.

Page transitions and loading states use **Framer Motion** (`motion.div` with
`initial`/`animate`) for subtle fade/slide-in — kept lightweight, no route
transition library.

## Type Safety

`types/index.ts` mirrors the backend's response DTOs 1:1 (`Session`,
`OptimizationResult`, `JobAnalysis`, `VersionSummary`, `ApiResponse<T>`,
`PageResponse<T>`). When the backend DTO shape changes, this is the one file
to update — TypeScript will then surface every call site that needs
adjusting.

## Build & Deployment

- **Dev**: `npm start` (CRA dev server, proxies nothing — calls the backend
  directly via `REACT_APP_API_URL`).
- **Prod**: `npm run build` → static bundle served by `nginx` (see
  `frontend/Dockerfile` + `nginx.conf`, which also handles SPA fallback
  routing — `try_files $uri /index.html`).

## Extension Points (Phases 2–5)

- New pages (cover letter, LinkedIn optimizer, job tracker) follow the same
  pattern: a `pages/X.tsx` + route entry in `App.tsx`, with API calls added
  to a new `api/x.ts` file.
- `useSessionStore` can be split into multiple stores if state grows
  unwieldy (e.g. a separate `jobTrackerStore`).
- Prompt Library UI (Phase 3) will need a new `api/prompts.ts` against the
  backend's `PromptTemplate` entity — no backend changes required, the
  repository already exists.
