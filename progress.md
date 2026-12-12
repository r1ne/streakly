# Progress log

Append-only. One entry per session, newest at the bottom. Copy this template:

```
## Session N — YYYY-MM-DD — F<id> <title>
- Outcome: done | partial | blocked
- What changed:
- Tests added:
- init.sh: PASSED | PARTIAL | FAILED (step, reason)
- Evidence: the RESULT line from init.sh, plus each extra verification command and its last output line
- Decisions made (and why):
- Next: F<id> or "finish F<id>: <exact step>"
```

---

## Session 0 — harness set-up
- Outcome: done
- What changed: added CLAUDE.md, AGENTS.md, feature-list.json (F01–F12), init.sh, progress.md, session-handoff.md, docs/gcp-setup.md.
- Tests added: none (no app code yet)
- init.sh: PASSED (all steps skipped, as expected)
- Decisions made:
  - Two services (Nuxt SSR web + Spring Boot API) so the DevOps part covers service-to-service config. The web server proxies /api/** so the browser never calls the API directly (no CORS).
  - Postgres in every test (Testcontainers), never H2, so tests match prod.
  - Client sends its local date as "today", so streaks follow the user's day, not UTC.
  - Hello-world deploy early (F04) to catch GCP problems before the app is big.
- Next: F01

## Session 1 — 2026-12-11 — harness fixes (no feature)
- Outcome: done
- What changed: init.sh fails when a done feature's files are missing, reports PARTIAL (exit 2) when SKIP_* switches are used, and ends with a RESULT line; added scripts/check-feature-list.mjs (status, depends_on, cycles, evidence, blocked notes), run as init.sh step 0; evidence required for done features (AGENTS.md, CLAUDE.md, progress template); .gitattributes forces LF on *.sh and mvnw; .claude/settings.json asks before mutating gcloud, docker push and git push and denies gate bypasses.
- Tests added: checker run against a broken copy of feature-list.json (5 errors caught); init.sh run with F01 marked done and no backend (fails), and with SKIP_E2E=1 (PARTIAL, exit 2).
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain | not built yet: backend frontend images e2e | 2026-12-10T20:36Z | no-commit
- Decisions made: PARTIAL exits 2 so it can't be mistaken for a pass; feature-list keeps its own field names (title, depends_on) rather than the skill template's.
- Next: F01

## Session 2 — 2026-12-11 — F01 Backend skeleton and quality gate
- Outcome: done
- What changed: backend/ generated from start.spring.io (Boot 4.1.3, Java 25, webmvc + actuator + validation, Maven wrapper 3.3.4 only-script); application.yml (PORT with 8080 default, only the health endpoint exposed); Spotless 3.12.0 with google-java-format 2.0.0 bound to verify; mvnw marked executable in git. Also: docs/gcp-setup.md rewritten for Windows PowerShell (separate commit).
- Tests added: HealthEndpointTest boots the app on a random port and checks GET /actuator/health returns 200 with "status":"UP" over real HTTP.
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend | not built yet: frontend images e2e | 2026-12-10T21:31Z | dddd8df. Spotless negative check: misformatted main() -> verify exit 1 (format violations), restored -> exit 0. Running app: /actuator/health -> {"status":"UP"}.
- Decisions made (and why): package dev.streakly; health test uses the JDK HttpClient so it needs no extra test dependency and avoids Boot 4's relocated test-client APIs; surefire only for now, failsafe/*IT arrive with Testcontainers in F05. Docker Desktop was set to its Docker VMM engine, whose VM never booted; switched it to the WSL 2 engine (settings-store.json EngineTypeWindows = wsl2, backup kept next to it).
- Next: F02 (needs Node 24; Node 22 is installed)

## Session 3 — 2026-12-11 — F02 Frontend skeleton with API proxy
- Outcome: done
- What changed: Node 24.24.0 installed with nvm-windows and made the default (user approved). frontend/ scaffolded with `npm create nuxt@latest` (minimal template, eslint + test-utils modules); tooling moved to devDependencies; .nvmrc 24; scripts dev/build/lint/typecheck/test:unit/test:e2e; runtimeConfig.apiBase (NUXT_API_BASE, default http://localhost:8080); server/api/[...].ts proxies /api/** with h3 proxyRequest (/api/health -> /actuator/health, 502 problem+json when the API is unreachable); BackendStatus component on the index page; typecheck now includes tests/.
- Tests added: backendPath.test.ts (alias, passthrough, query string), backendStatus.test.ts (UP/DOWN/malformed), BackendStatus.nuxt.test.ts (up, down, 502 via registerEndpoint + mountSuspended). 9 tests.
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend | not built yet: images e2e | 2026-12-10T21:44Z | ddfde92. Built server against :8080 shows 'Backend: up'; against an unreachable port shows 'Backend: down' with /api/health 502 and no crash; POST forwarded (Spring 405).
- Decisions made (and why): TypeScript 6.0.3, not 7.x: npm resolved the newest version the dependency tree's peers allow. Playwright not installed yet (F10 adds it with the specs); the test:e2e script exists now as F02 requires. Vitest split into a plain-Node "unit" project and a "nuxt" project for components. Verified with the production build (`node .output/server/index.mjs`) rather than the dev server, since that is what ships.
- Next: F03

## Session 4 — 2026-12-11 — F03 Containerize both apps
- Outcome: done
- What changed: backend/Dockerfile (temurin 25 JDK build, 25 JRE runtime, user app), frontend/Dockerfile (node:24-slim build and runtime, .output only, user node), .dockerignore in each, docker-compose.yml (db always on with pg_isready healthcheck and a db-data volume; api and web under the app profile with healthchecks; web depends on api healthy), AGENTS.md command note.
- Tests added: none in code (packaging feature); verified by builds, container checks and the compose stack (see evidence).
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend images | not built yet: e2e | 2026-12-10T21:52Z | 1ac9953. Non-root uids 999/1000; PORT honoured (9090/9091); stack healthy in 12s; :3000 shows 'Backend: up'.
- Decisions made (and why): the backend image runs only compile/package goals instead of `package -DskipTests`, which CLAUDE.md forbids; tests already run in the gate and will need Docker from F05. Healthchecks avoid adding curl to the images (bash /dev/tcp, node fetch). The api port isn't published so it never clashes with a local spring-boot:run on 8080. Dev Postgres credentials (streakly/streakly) are in docker-compose.yml on purpose: local only.
- Next: F04 if docs/gcp-setup.md steps 1-5 are done; otherwise mark F04 blocked and do F05

## Session 5 — 2026-12-11 — F04 Deploy hello-world to Cloud Run
- Outcome: done
- What changed: images built locally for linux/amd64, tagged 7b45929 and pushed to Artifact Registry; streakly-api deployed (512Mi, cpu-boost, 0–2 instances), then streakly-web with NUXT_API_BASE set to the API URL. docs/deploy.md written (PowerShell 5.1): build, push, deploy, verify, rollback, take-down, deploy log.
- Tests added: none in code (deployment feature); verified against the live services (see evidence).
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend images | not built yet: e2e | 2026-12-10T22:04Z | 7b45929. Live: web /api/health -> UP, page shows 'Backend: up'; api cpu-boost true, 512Mi.
- Decisions made (and why): prerequisites checked read-only first (auth, project, billing, APIs, AR repo, docker helper, org policy allows allUsers). Images built locally instead of Cloud Build (free, same Dockerfiles as the gate). Both services public: the web must be, and a private API would need ID tokens in the proxy — logged as an open point. Default compute service account until F11. gcloud wasn't on this session's PATH (installed after the app started), so it was called by full path; the user's saved PROJECT_ID/REGION were read from the user environment.
- Next: F05

## Session 6 — 2026-12-11 — F05 Database and schema
- Outcome: done
- What changed: pom.xml gets data-jpa, flyway (+ flyway-database-postgresql), postgresql, and the test starters plus spring-boot-testcontainers and Testcontainers' junit-jupiter and postgresql modules, all as generated by start.spring.io; failsafe turned on; spring-boot:run uses the "local" profile. V1 migration creates habits and check_ins (unique (habit_id, day), cascade delete). application.yml: ddl-auto validate, open-in-view off, health shows component statuses. application-local.yml points at the compose db. Compose api gets SPRING_DATASOURCE_* and waits for db healthy.
- Tests added: TestcontainersConfiguration (postgres:16-alpine via @ServiceConnection); HealthEndpointTest renamed HealthEndpointIT and now asserts db UP; SchemaIT (6 tests: V1 applied, duplicate check-in rejected, other days/habits allowed, cascade delete only hits that habit, missing habit rejected, 60-char name limit).
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend images | not built yet: e2e | 2026-12-11T09:07Z | 2a27ca3. Planted failures (no unique, no cascade) each failed the matching test. Local spring-boot:run and the compose stack both show db UP.
- Decisions made (and why): no JPA entities yet, since Habit and CheckIn belong to F06/F07; the schema is tested with plain SQL instead. No datasource URL in application.yml, so a container without SPRING_DATASOURCE_* fails fast instead of silently using localhost. Two test contexts (web on a random port, and plain) mean two Postgres containers per run; acceptable at ~3 s each.
- Next: F06

## Session 7 — 2026-12-11 — F06 Habits API
- Outcome: done
- What changed: baseline was red at start because Docker Desktop wasn't running (now a per-user install at %LOCALAPPDATA%\Programs\DockerDesktop); started it, gate green. Added habit/ (Habit entity, HabitName rule, HabitRepository oldest-first query, HabitService, HabitController, DTO records) and web/ApiExceptionHandler (ProblemDetail for domain and framework errors, including unknown paths).
- Tests added: HabitNameTest (10 unit tests: strip, blank/null, 60/61, trim-then-length, emoji counted as one); HabitApiIT (25 MockMvc tests on Testcontainers covering POST, GET, PATCH, DELETE, malformed input and unknown paths).
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend images | not built yet: e2e | 2026-12-11T16:27Z | 9dc0786. Planted failures (no strip, no limit, newest-first) each failed the matching tests. Live through the web proxy: 201/200/204, 400 and 404 as application/problem+json.
- Decisions made (and why): the name rule lives in a plain record (HabitName) so it is unit-tested without Spring, as AGENTS.md asks. Length counts code points to match Postgres varchar. createdAt is set in Java truncated to microseconds, so the POST response equals later reads. One advice class extends ResponseEntityExceptionHandler, so every error, Spring's own included, is ProblemDetail; this also replaces the Whitelabel 404 the user saw on the API root. last7Days is built in the service with done=false; F07 replaces it.
- Next: F07

## Session 8 — 2026-12-11 — F07 Check-ins and streaks
- Outcome: done
- What changed: streak/StreakCalculator (pure: current with the yesterday fallback, longest, last7Days); checkin/ (read-only CheckIn entity, CheckInRepository with insert-on-conflict-do-nothing, delete and a one-query projection, FutureDayRule with an injected Clock, CheckInService, CheckInController for PUT/DELETE /api/habits/{id}/check-ins/{day}); Clock bean; HabitService.list now fills real streaks from two queries; ApiExceptionHandler maps FutureDayException to 400.
- Tests added: StreakCalculatorTest (16: none, today, yesterday fallback, gap, past longest, month/Feb/leap/year boundaries, order and duplicates, after-today, last7Days); FutureDayRuleTest (5, fixed clocks incl. a non-UTC clock zone); CheckInApiIT (14: idempotent PUT/DELETE, 404, future 400, UTC+1 allowed, malformed day, per-habit streaks, fixed query count).
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend images | not built yet: e2e | 2026-12-11T16:38Z | 52c12de. 77 tests. Four planted failures each caught. Live via the web proxy: ticks, streaks, untick and the future-day 400 behave per contract.
- Decisions made (and why): PUT is one SQL upsert rather than read-then-insert, so concurrent ticks can't hit the unique constraint. The list loads all check-ins in one query and groups them in memory (fine at single-user scale; could filter by day range later). Query count is proven with Hibernate statistics toggled at runtime, so no extra test context. A check-in after today (allowed by the +1 slack) counts toward longest, not current, which follows the rules as written.
- Next: F08

## Session 9 — 2026-12-11 — F08 Frontend: manage habits
- Outcome: done
- What changed: frontend gets pages/index.vue (NuxtPage in app.vue), components AddHabitForm and HabitRow (inline rename with Enter/Escape, in-page delete confirmation), composables/useHabits (SSR useFetch keyed 'habits', today via useState, browser date on mount), utils localDate and problem, types/habit.ts.
- Tests added: localDate.test.ts (time zones via process.env.TZ, local midnight, UTC-differs cases, rollovers), problem.test.ts, AddHabitForm/HabitRow/HabitsPage .nuxt tests (registerEndpoint stand-in API). 31 Vitest tests.
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend images | not built yet: e2e | 2026-12-11T16:49Z | 6149fc4. Three planted failures each caught. Clicked through in the in-app browser against the compose stack: add, validation error, rename Enter/Escape, delete confirm/cancel, empty state, no console errors or hydration warnings.
- Decisions made (and why): no client-side validation, so the API stays the single source of name rules and messages. today uses useState so SSR and hydration agree, and refetches only when the browser's date differs. The delete confirmation focuses Cancel so a stray Enter is harmless. A DELETE 204 shows as ERR_ABORTED in browser network logs (body never read); checked headers, not a bug.
- Next: F09

## Session 10 — 2026-12-11 — F09 Frontend: weekly grid and streaks
- Outcome: done
- What changed: utils/dayLabel.ts (weekday/day/month from YYYY-MM-DD, no UTC); useHabits.toggleDay (optimistic flip, PUT/DELETE, rollback and rethrow on failure, refresh on success); HabitRow shows 7 day toggle buttons (aria-pressed, aria-label "Read, Tue 8 Dec", aria-current on today) and "Current streak: N · Longest: M"; index.vue passes toggleDay.
- Tests added: dayLabel.test.ts; HabitRow grid tests; HabitsPage toggle tests with stand-in PUT/DELETE/GET endpoints (optimistic, untick, rollback on a 500 ProblemDetail). 47 Vitest tests.
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend images | not built yet: e2e | 2026-12-11T16:59Z | 6912f53. Three planted failures each caught. In-app browser on the compose stack: streak 2 after ticking yesterday and today, 1 after unticking today; real rollback with the api container stopped; 375px with no horizontal scroll; clean console on load.
- Decisions made (and why): streaks are refetched after each toggle instead of recomputed in the browser, so the server stays the only place streak rules live. The list is replaced, not mutated, because useFetch data is a shallow ref (mutating it didn't re-render; a test caught it). A day ignores clicks while its request is in flight, so a double-click can't send PUT then DELETE.
- Next: F10

## Session 11 — 2026-12-11 — F10 End-to-end tests
- Outcome: done
- What changed: @playwright/test 1.66 (devDependency); frontend/playwright.config.ts (Chromium, baseURL from BASE_URL, forbidOnly, retries 0); tests/e2e/fixtures.ts (per-test name prefix with cleanup, console guard, row/day helpers); habits.spec.ts (add + reload, rename, delete, empty-name error); streaks.spec.ts (today 1 -> 0, yesterday + today = 2 after reload). eslint.config.mjs ignores Playwright output. init.sh step 5 was already in place and is now active.
- Tests added: 6 Playwright tests.
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend images e2e | not built yet: none | 2026-12-11T17:22Z | 2a2c34a. Planted: toggleDay without refresh() in the web image -> the 2 streak tests fail; a spec expecting streak 3 -> ./init.sh exits 1 with no RESULT line. No e2e habits left in the db.
- Decisions made (and why): tests share the dev database, so each uses a unique name prefix and deletes its habits, and none assumes an empty list. Today/yesterday come from aria-current="date", not date maths in the test. retries 0 so flakiness shows. The lint ignore was found by the planted-failure run: a failed run leaves a minified HTML report that `eslint .` then tried to lint.
- Next: F11 (needs GCP steps 6–8 from the user first)

## Session 12 — 2026-12-11 — F11 Production database and full deploy
- Outcome: blocked
- What changed: nothing in code. F11 set to blocked in feature-list.json.
- init.sh: PASSED (baseline)
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend images e2e | not built yet: none | 2026-12-11T17:44Z | 06f178a
- Decisions made (and why): read-only gcloud checks showed steps 6–7 of docs/gcp-setup.md done (streakly-db RUNNABLE, database and user, db-password secret) but step 8 not done (no streakly-api or streakly-web service account, no cloudsql.client or secretAccessor grant). AGENTS.md says to block rather than create IAM resources. No other feature is eligible: F12 depends on F11.
- Next: user completes step 8, then F11

## Session 13 — 2026-12-11 — F11 Production database and full deploy
- Outcome: done
- What changed: postgres-socket-factory 1.31.2 (runtime) and a Hikari pool of 5 in the backend; CloudSqlConnectorTest; e2e test renamed to match F11's `-g 'add a habit'`; docs/deploy.md covers the database, service accounts, the secret, verification, the Flyway rollback caveat and Cloud SQL stop/start. Deployed 96df386: streakly-api-00002-z5l (then 00003-wrq as the redeploy check) and streakly-web-00002-d6c.
- Tests added: CloudSqlConnectorTest (fails with ClassNotFoundException without the dependency).
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend images e2e | not built yet: none | 2026-12-11T18:01Z | 96df386. Prod health shows db UP; the Playwright 'add a habit' test passed against prod; a habit ticked in the prod UI survived an API redeploy; both services run as their own service accounts; the password is only a secret reference.
- Decisions made (and why): the datasource URL goes through --env-vars-file, because on Windows gcloud is a .cmd file and cmd.exe splits arguments at '&'. The secret is referenced as :latest, so a rotated password is picked up by new instances. Hikari capped at 5 for db-f1-micro's ~25 connections. The redeploy check used the same image, which still produced a new revision.
- Next: F12 (needs GCP step 9 and the repo on GitHub)

## Session 14 — 2026-12-11 — F12 CI/CD pipeline
- Outcome: done
- What changed: .github/actions/gate (shared CI gate), .github/workflows/ci.yml (PRs to main) and deploy.yml (push to main: gate, WIF auth, push SHA-tagged images, deploy api then web, smoke test); scripts/smoke.sh; init.sh executable in git; docs/deploy.md CI/CD section. GitHub: repo made public (by the user), branch protection on main requiring "init.sh gate", enforced for admins.
- Tests added: scripts/smoke.sh (checked against prod and a wrong URL). The workflows themselves were tested on GitHub: green PR, planted red PR blocked, merge, deploy.
- init.sh: PASSED
- Evidence: RESULT: PASSED | ran: harness toolchain backend frontend images e2e | not built yet: none | 2026-12-11T18:56Z | 5fc677b. CI 48848843828 success; planted failure 48849879704 failed and the merge was refused; revert 48850605114 success; deploy 48851336538 success with smoke test PASSED; prod on :5fc677b… with its own service accounts.
- Decisions made (and why): the repo went public because a free account can't protect branches of a private repo, and "blocks merge on failure" needs that. The deploy is one job so the images the gate tested are the ones pushed. Full commit SHA as the image tag. Docs and state-only commits don't redeploy (paths-ignore), but CI still runs on their PRs, since the check is required. PR 1 was squash-merged so main never held the planted failure.
- Mistakes: `git revert -q` isn't valid, so the first revert didn't happen while the summary said it had; caught and fixed before relying on it. Earlier, a stray file from a cmd.exe redirect was committed in F11 (fixed in 279fe8d); now checking what `git add` picks up before each commit.
- Next: none (all 12 features done)

## Session 15 — 2026-12-12 — F13 Accounts: sign up, log in, own habits
- Outcome: done
- What changed:
  - **Feature:** new feature F13 (the user asked for accounts). AGENTS.md no longer says "no authentication".
  - **Backend:**
    - `dev.streakly.account`: EmailAddress, PasswordRule, Account, AccountService, AccountUser, AuthController (`/api/auth/register|login|logout|me`).
    - `dev.streakly.security.SecurityConfig`.
    - Habits and check-ins scoped to the account.
    - Flyway V2 (accounts, habits.account_id, ownerless habits deleted) and V3 (Spring Session tables).
    - Session cookie settings in application.yml.
  - **Frontend:** useAuth, the auth.global middleware, the authRedirect util, AuthForm, the /login and /signup pages, AccountMenu in the header, and 401 handling in useHabits.
  - **Harness:**
    - The e2e fixtures sign up a fresh account per test.
    - smoke.sh checks /login and the 401.
    - docs/deploy.md says not to roll the API back past F13.
- Tests added:
  - **Backend:** AuthApiIT (real HTTP, cookie attributes, session row), OwnershipIT, MigrationV2IT, EmailAddressTest, PasswordRuleTest. SchemaIT, HabitApiIT and CheckInApiIT were updated.
  - **Frontend:** authRedirect, problemStatus, AuthForm, AuthPages (login, sign-up, account menu), and the expired-session case on the habits page.
  - **E2E:** auth.spec.ts (6 tests).
- init.sh: PASSED
- Evidence:
  - init.sh: RESULT: PASSED | ran: harness toolchain backend frontend images e2e | not built yet: none | 2026-12-12T15:32Z | c56c772 (the F13 working tree before its commit, 41f2009).
  - GitHub: PR #3 CI 48992123557 pass; merged as 698fc0b; deploy 48992511680 success with the smoke test PASSED.
  - Production: `curl .../api/habits?today=2026-01-01` -> 401. Sign-up cookie `Secure; HttpOnly; SameSite=Lax; Max-Age=2592000`. Logout -> 204, then /me -> 401.
- Decisions made (and why):
  - **One feature:** the API locking and the login UI can't land apart without breaking the gate.
  - **Sessions in Postgres** (Spring Session JDBC) instead of JWTs: they survive redeploys, work across instances, can be revoked by logging out, and need no new secret.
  - **CSRF off:** the cookie is SameSite=Lax and the browser only talks same-origin to Nuxt.
  - **404 for another account's habit,** so habit ids don't leak.
  - **The user's choices:** delete the ownerless habits, and keep the scope to sign up, log in and log out.
- Mistakes: the first planted "open API" change used a `sed` pattern that didn't match the formatted file, so that run tested unchanged code. Caught by checking the match count and redone properly. My first production logout curl got 411 because a bare `-X POST` sends no Content-Length; browsers send one, and it gave 204 with the header.
- Next: none in feature-list.json. Candidates are under "Open issues" in session-handoff.md.
