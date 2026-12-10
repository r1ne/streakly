# Session handoff

Overwritten at the end of every session. The next session reads this right after `progress.md`.

Last updated: 2026-12-11 (session 5, F04 done)

## Current state
- F01–F04 done. Both services run on Cloud Run in europe-west1 from images tagged `7b45929`:
  - web: https://streakly-web-osfsbtkmyq-ew.a.run.app (shows "Backend: up")
  - api: https://streakly-api-osfsbtkmyq-ew.a.run.app
- `docs/deploy.md` has the exact build/push/deploy/verify/rollback commands (PowerShell 5.1) and a deploy log.
- `./init.sh` passes with steps 0–4 running. Only e2e waits, for F10. The gate never touches the cloud.
- Node 24.24.0 is active; Docker Desktop runs on the WSL 2 engine and must be running for the gate.

## Next step
- F05: database and schema. Add spring-boot-starter-data-jpa, spring-boot-starter-flyway, the postgresql driver and Testcontainers (with `@ServiceConnection`); V1 migration for `habits` and `check_ins` per AGENTS.md; local profile pointing at the compose `db` (postgres:16-alpine, db/user/password `streakly`, port 5432); add `depends_on: db` (healthy) to `api` in docker-compose.yml. Health must then include the db.
- Note for F05: once the API needs a database, the deployed Cloud Run API will fail to start on its next deploy until F11 wires Cloud SQL. Don't redeploy before F11.

## Files touched last session
- docs/deploy.md (new), feature-list.json, progress.md, session-handoff.md

## Open issues / things noticed
- The Cloud Run API is public (`--allow-unauthenticated`), like the web. It could be made private later (proxy adds an ID token). Decide in F11 or F12.
- Both services use the default compute service account until F11.
- Services are left deployed; they scale to zero and cost nothing while idle. `docs/deploy.md` → "Taking it down" removes them.
- gcloud isn't on PATH in Claude sessions started before it was installed, and `$env:PROJECT_ID`/`$env:REGION` are missing there too. Restarting the Claude app fixes both; otherwise call `%LOCALAPPDATA%\Google\Cloud SDK\google-cloud-sdk\bin\gcloud.cmd` and read the user variables.
- `init.sh` cleanup runs `docker compose --profile app down`, which also stops a `db` started by hand.
- npm 11 warns that `esbuild`'s install script isn't approved. Builds work without it.
- JDK 25 warnings during backend tests (Spotless `sun.misc.Unsafe`; Mockito self-attach). Harmless today.

## Human actions pending
- None for F05–F10. GCP steps 6–8 of `docs/gcp-setup.md` (Cloud SQL, secret, service accounts) are needed before F11; Cloud SQL bills while it exists, so create it when F11 starts.
