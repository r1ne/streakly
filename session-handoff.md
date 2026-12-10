# Session handoff

Overwritten at the end of every session. The next session reads this right after `progress.md`.

Last updated: 2026-12-11 (session 3, F02 done)

## Current state
- F01 and F02 done. `backend/` is Spring Boot 4.1.3 / Java 25; `frontend/` is Nuxt 4.7.1 with a generic `/api/**` proxy (`server/api/[...].ts`) and an index page showing "Backend: up/down".
- `./init.sh` passes with steps 0–3 running (harness, toolchain, backend, frontend). Images and e2e wait for F03 and F10.
- Node 24.24.0 is the active nvm-windows version. Docker Desktop runs on the WSL 2 engine and must be running for the gate.

## Next step
- Start F03: multi-stage Dockerfiles for `backend/` (JDK 25 build, JRE 25 runtime, non-root, honours PORT) and `frontend/` (Node 24 build, `.output/` runtime, non-root, honours PORT), `.dockerignore` in each, and `docker-compose.yml` with `db` always on and `api` + `web` under the `app` profile with healthchecks, image names `streakly-api:local` / `streakly-web:local`.
- The web container's runtime is `node .output/server/index.mjs` with `PORT` and `NUXT_API_BASE` (verified locally in F02).

## Files touched last session
- frontend/ (package.json, package-lock.json, nuxt.config.ts, vitest.config.ts, eslint.config.mjs, tsconfig.json, .nvmrc, .nuxtrc, .gitignore, app/app.vue, app/components/BackendStatus.vue, app/utils/backendStatus.ts, server/api/[...].ts, server/utils/backendPath.ts, tests/unit/*), feature-list.json, progress.md, session-handoff.md

## Open issues / things noticed
- npm 11 warns that `esbuild`'s install script isn't approved (`npm install-scripts`). Builds work without it; approve it only if a build ever complains about esbuild.
- The `test:e2e` script calls Playwright, which isn't installed until F10.
- `init.sh` cleanup runs `docker compose --profile app down`, which also stops a `db` started by hand with `docker compose up -d db`.
- JDK 25 warnings during backend tests (Spotless uses `sun.misc.Unsafe`; Mockito self-attaches). Harmless today; a later JDK may need Mockito as a `-javaagent` in surefire.

## Human actions pending
- GCP set-up (`docs/gcp-setup.md` steps 1–5) must be done before F04. Nothing local depends on F04, so if it's blocked, mark it blocked and continue with F05.
- In PowerShell, set the GCP variables with `$env:REGION = "europe-west1"` (as in docs/gcp-setup.md step 0), not `set REGION=...`.
