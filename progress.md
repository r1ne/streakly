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
