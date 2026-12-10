# Session handoff

Overwritten at the end of every session. The next session reads this right after `progress.md`.

Last updated: 2026-12-11 (session 2, F01 done)

## Current state
- F01 done: `backend/` is a Spring Boot 4.1.3 / Java 25 app (package `dev.streakly`) with web, actuator and validation. `./mvnw verify` runs Spotless check and `HealthEndpointTest`.
- `./init.sh` passes with steps 0–2 running (harness, toolchain, backend). Frontend, images and e2e wait for F02, F03 and F10.
- Docker Desktop now runs on the WSL 2 engine (it was stuck on Docker VMM). It must be running for the gate.

## Next step
- Start F02: install Node 24 first (`node -v` shows 22, and init.sh requires 24 once `frontend/` exists), then scaffold Nuxt 4 in `frontend/` with `npm create nuxt@latest`, add @nuxt/eslint, typecheck, Vitest, the `/api/**` proxy and the Backend up/down page.

## Files touched last session
- backend/ (pom.xml, mvnw, mvnw.cmd, .mvn/wrapper/, src/main/java/dev/streakly/StreaklyApiApplication.java, src/main/resources/application.yml, src/test/java/dev/streakly/HealthEndpointTest.java), feature-list.json, progress.md, session-handoff.md, docs/gcp-setup.md

## Open issues / things noticed
- Node is 22; F02 needs Node 24.
- `init.sh` cleanup runs `docker compose --profile app down`, which also stops a `db` started by hand with `docker compose up -d db`.
- Test runs print JDK 25 warnings (Spotless uses `sun.misc.Unsafe`; Mockito self-attaches as an agent). Harmless today; Mockito's warning says self-attach will stop working in a future JDK, so a later feature may need to add Mockito as a `-javaagent` in surefire.

## Human actions pending
- GCP set-up (`docs/gcp-setup.md` steps 1–5) must be done before F04. Nothing local depends on F04, so if it's blocked, mark it blocked and continue with F05.
