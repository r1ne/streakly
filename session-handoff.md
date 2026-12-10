# Session handoff

Overwritten at the end of every session. The next session reads this right after `progress.md`.

Last updated: 2026-12-11 (session 4, F03 done)

## Current state
- F01, F02 and F03 done. Images `streakly-api:local` and `streakly-web:local` build from `backend/Dockerfile` and `frontend/Dockerfile`; `docker-compose.yml` runs `db` always and `api` + `web` under the `app` profile, all with healthchecks.
- `./init.sh` passes with steps 0–4 running (harness, toolchain, backend, frontend, images). Only e2e waits, for F10.
- Node 24.24.0 is the active nvm-windows version. Docker Desktop runs on the WSL 2 engine and must be running for the gate.

## Next step
- F04 is next in order but `requires_human`: check read-only that docs/gcp-setup.md steps 1–5 are done (`gcloud config get project`, `gcloud services list --enabled`, `gcloud artifacts repositories list`). If they are, deploy per F04 and ask before every deploy/push command. If not, tell the user what's missing, set F04 to `blocked` with a note, and start F05 (database and schema).
- For F05: the compose `db` service is ready (postgres:16-alpine, db/user/password `streakly`, port 5432). Add `depends_on: db` to `api` in compose when the API starts using it.

## Files touched last session
- backend/Dockerfile, backend/.dockerignore, frontend/Dockerfile, frontend/.dockerignore, docker-compose.yml, AGENTS.md, feature-list.json, progress.md, session-handoff.md

## Open issues / things noticed
- `init.sh` cleanup runs `docker compose --profile app down`, which also stops a `db` started by hand with `docker compose up -d db`.
- Image builds add about a minute to each `init.sh` run when layers are cached.
- npm 11 warns that `esbuild`'s install script isn't approved. Builds work without it.
- The `test:e2e` script calls Playwright, which isn't installed until F10.
- JDK 25 warnings during backend tests (Spotless uses `sun.misc.Unsafe`; Mockito self-attaches). Harmless today.

## Human actions pending
- GCP set-up (`docs/gcp-setup.md` steps 1–5) before F04. In PowerShell set the variables with `$env:REGION = "europe-west1"` (step 0), not `set REGION=...`.
