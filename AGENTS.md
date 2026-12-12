# AGENTS.md — Streakly

Streakly is a small habit tracker. You create habits, tick them off each day and
see your streaks. It exists to practise harness engineering across the full stack:
frontend, backend, database, QA and deployment to Google Cloud. Keep it small.
Breadth over features. Accounts are email + password (F13); each account sees only its own
habits. No email is ever sent, so there is no verification or password reset (out of scope).

## Stack

| Layer     | Choice                                                                    |
|-----------|---------------------------------------------------------------------------|
| Frontend  | Nuxt 4 (latest 4.x) + Vue 3 + TypeScript, SSR, in `frontend/`             |
| Backend   | Java 25, Spring Boot 4.1.x, Maven wrapper, in `backend/`                  |
| Database  | PostgreSQL 16; Flyway migrations; Spring Data JPA                         |
| QA        | Backend: JUnit 5, Spring Boot Test, Testcontainers, Spotless             |
|           | Frontend: ESLint (@nuxt/eslint), `nuxi typecheck`, Vitest (@nuxt/test-utils) |
|           | End-to-end: Playwright (TypeScript) against the docker compose stack      |
| Runtime   | Node 24 LTS for the frontend                                              |
| Packaging | Two Docker images: `streakly-api`, `streakly-web`                         |
| Deploy    | Two Cloud Run services + Cloud SQL + Artifact Registry + Secret Manager  |
| CI/CD     | GitHub Actions                                                            |

### How the pieces talk

```
browser ──► streakly-web (Nuxt SSR, :3000)
              └─ server/api/[...].ts proxies /api/** ──► streakly-api (Spring, :8080) ──► Postgres
```

The browser only ever calls the Nuxt server. Nuxt forwards `/api/**` to the backend
at `NUXT_API_BASE` (runtime config). No CORS configuration is needed or allowed.

### Version notes

- Generate the backend with start.spring.io (or its API) using the latest Spring Boot 4.1.x and Java 25. Don't hand-write the pom from memory.
- Spring Boot 4 has modular starters. Use the starter for each technology (for example `spring-boot-starter-flyway`), not just the bare library, or auto-configuration won't run.
- Scaffold the frontend with `npm create nuxt@latest`. Nuxt 4 keeps app code in `frontend/app/` and Nitro server code in `frontend/server/`.
- If a version above doesn't resolve, pick the newest stable one, record why in `progress.md` and carry on.

## Start of every session

1. Read the latest entry in `progress.md`, then `session-handoff.md`.
2. Run `./init.sh`. If it fails, fixing the baseline **is** the task. Do not start new work on a red baseline.
3. Open `feature-list.json`. Pick the **first** feature with `"status": "todo"` whose `depends_on` are all `"done"`. Work on that feature only.
4. If the feature has `"requires_human": true`, check that its `human_prerequisite` is in place (read-only `gcloud` checks are fine). If it isn't, tell the user exactly what is missing, set the feature to `"blocked"` with a note, and pick the next eligible feature instead. When the user says the prerequisite is done, set it back to `"todo"`.

## Working rules

- **One feature per session.** Don't refactor or extend features you weren't assigned. Note anything you spot in `session-handoff.md` under "Open issues".
- **Tests first or alongside.** Every behaviour in a feature's `acceptance` list needs a test that would fail without the code.
- **Done means verified.** A feature becomes `"done"` only when every command in its `verification` list passes **and** `./init.sh` prints `init.sh PASSED` (a `PARTIAL` run from `SKIP_*` switches doesn't count). Record the proof in the feature's `evidence` field: the `RESULT:` line from `init.sh` plus each extra verification command and its last output line. Never mark something done based on intent or partial work. If blocked, set `"status": "blocked"` and explain in `notes`. `init.sh` runs `scripts/check-feature-list.mjs`, which rejects a done feature with no evidence or with dependencies that aren't done.
- **Real Postgres in tests.** Backend integration tests use Testcontainers. Never H2 or SQLite.
- **Schema changes go through Flyway only** (`backend/src/main/resources/db/migration/V<n>__<name>.sql`). Never edit an applied migration. `spring.jpa.hibernate.ddl-auto=validate`.
- **Thin controllers.** Business rules (streaks, date validation) live in plain services with unit tests that need no Spring context.
- **Dates are client-local.** Check-in dates are `LocalDate` strings (`YYYY-MM-DD`) sent by the client. The server never converts them through a time zone.
- **No secrets in the repo.** Config via env vars (`SPRING_DATASOURCE_*`, `NUXT_API_BASE`, `PORT`). `.env` files are gitignored. Prod secrets live in Secret Manager.
- **Keep dependencies minimal.** No UI component library and no state library; plain Vue + scoped CSS is enough. Say why in the commit message when adding any dependency.
- **Cloud safety.** Read-only `gcloud` commands (`list`, `describe`, `logs read`) are fine. Ask the user before any `gcloud` command that creates, deletes or resizes a billable resource, changes IAM, or deploys.
- **Small commits.** Message format: `F<id>: <what changed>`.

## Repository layout (target)

```
backend/
  mvnw, pom.xml, Dockerfile
  src/main/java/.../streakly/
    habit/          Habit entity, repository, service, controller, DTOs
    checkin/        CheckIn entity, repository, service, controller
    streak/         StreakCalculator (pure logic)
  src/main/resources/
    application.yml
    db/migration/   Flyway SQL
  src/test/java/... unit tests + *IT integration tests (Testcontainers)
frontend/
  package.json, nuxt.config.ts, Dockerfile, playwright.config.ts
  app/              pages/, components/, composables/, utils/
  server/api/[...].ts   proxy to backend
  tests/unit/       Vitest
  tests/e2e/        Playwright
docker-compose.yml  db always; api + web under the "app" profile
init.sh             the quality gate
scripts/check-feature-list.mjs  validates feature-list.json (run by init.sh)
.gitattributes      forces LF on shell scripts and mvnw (Windows checkouts)
.claude/settings.json  permission rules: cloud changes ask first, gate bypasses denied
feature-list.json   the work queue (source of truth for status)
progress.md         append-only session log
session-handoff.md  overwritten at the end of each session
docs/gcp-setup.md   one-time manual cloud set-up (done by the user)
docs/deploy.md      deploy and rollback commands (written by the agent)
```

## Commands

```bash
docker compose up -d db                        # local Postgres on :5432
(cd backend && ./mvnw spring-boot:run)         # API on :8080, "local" profile → needs the compose db above
(cd frontend && npm run dev)                   # UI on :3000, NUXT_API_BASE=http://localhost:8080
(cd backend && ./mvnw verify)                  # format check + unit + integration tests
(cd frontend && npm run lint && npm run typecheck && npm run test:unit)
docker compose --profile app up -d --wait      # full stack in containers (web on :3000; api not published, web reaches it as http://api:8080)
(cd frontend && npx playwright test)           # e2e against http://localhost:3000
./init.sh                                      # full gate
```

## Data model

- `accounts`: `id` bigserial pk, `email` varchar(254) not null **unique**, stored trimmed and lower-cased,
  `password_hash` varchar(100) not null (`{bcrypt}…`, never the password), `created_at` timestamptz default now().
- `habits`: `id` bigserial pk, `account_id` fk → accounts on delete cascade, not null,
  `name` varchar(60) not null, `created_at` timestamptz default now().
- `check_ins`: `id` bigserial pk, `habit_id` fk → habits on delete cascade, `day` date not null,
  `created_at` timestamptz default now(), **unique (habit_id, day)**.
- `spring_session`, `spring_session_attributes`: login sessions, Spring Session's own schema (V3).

## API contract

| Method | Path                                   | Result                                                             |
|--------|----------------------------------------|--------------------------------------------------------------------|
| GET    | `/actuator/health`                     | 200 `{"status":"UP", ...}`; includes db once F05 is done          |
| POST   | `/api/auth/register`                   | 201 `{id, email}` and a session; 400 invalid email or password; 409 email taken |
| POST   | `/api/auth/login`                      | 200 `{id, email}` and a new session; 401 wrong password or unknown email (same message) |
| POST   | `/api/auth/logout`                     | 204; ends the session (fine without one)                           |
| GET    | `/api/auth/me`                         | 200 `{id, email}`; 401 without a session                          |
| GET    | `/api/habits?today=YYYY-MM-DD`         | 200 list, oldest first: `{id, name, createdAt, currentStreak, longestStreak, last7Days:[{day, done}]}` |
| POST   | `/api/habits`                          | 201 `{id, name, createdAt}`; 400 if name blank or > 60 chars       |
| PATCH  | `/api/habits/{id}`                     | 200 renamed habit; 400 invalid; 404 missing                        |
| DELETE | `/api/habits/{id}`                     | 204; 404 missing (check-ins removed by cascade)                    |
| PUT    | `/api/habits/{id}/check-ins/{day}`     | 204, idempotent; 404 unknown habit; 400 if `day` is in the future  |
| DELETE | `/api/habits/{id}/check-ins/{day}`     | 204, idempotent; 404 unknown habit                                 |

Errors use Spring's `ProblemDetail` (RFC 9457) JSON.

**Accounts and sessions:** every `/api/habits/**` call needs a session and answers 401 without
one. The session is the HttpOnly, SameSite=Lax `SESSION` cookie (30 days, Secure on HTTPS),
stored in Postgres by Spring Session; the Nuxt proxy passes it through, so it belongs to the web
origin. Habits are always scoped to the logged-in account: another account's habit answers
**404**, exactly like a missing one. Emails are compared trimmed and lower-cased. Passwords are
8+ characters and at most 72 UTF-8 bytes (bcrypt's limit), with no composition rules.

**Future check:** a `day` is "in the future" if it is later than the server's UTC date
plus one day. That slack lets clients in any time zone tick off their own "today".

**Streak rules** (relative to the `today` the client sends):
- `currentStreak`: consecutive checked days ending on `today`. If `today` isn't checked yet,
  count back from yesterday instead, so a streak doesn't drop to 0 in the morning.
- `longestStreak`: longest run of consecutive checked days ever.
- `last7Days`: `today` and the six days before it, oldest first.

## End of every session

1. Run `./init.sh` and copy its `RESULT:` line into the progress entry's Evidence line.
2. Append an entry to `progress.md` using the template at the top of that file.
3. Overwrite `session-handoff.md`: current state, exact next step, open issues.
4. Update the feature's `status`, `notes` and (when done) `evidence` in `feature-list.json`.
5. Commit.
