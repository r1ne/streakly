# Session handoff

Overwritten at the end of every session. The next session reads this right after `progress.md`.

Last updated: 2026-12-11 (session 12, F11 blocked on GCP step 8)

## Current state
- F01–F10 done. The MVP is complete and every `init.sh` step runs: harness, toolchain, backend (77 tests), frontend (lint, typecheck, 47 Vitest tests, build), images, and e2e (6 Playwright tests against the compose stack).
- **E2E layout:** `frontend/playwright.config.ts`, `frontend/tests/e2e/{fixtures.ts,habits.spec.ts,streaks.spec.ts}`.
  - Use `test` and `expect` from `./fixtures`, not from `@playwright/test`, to get the cleanup and console guard.
  - Name habits with the `habitPrefix` fixture; anything starting with it is deleted after the test.
  - Quick loop: `docker compose --profile app up -d --wait --build`, then `(cd frontend && npx playwright test)`, then `docker compose --profile app down`.
- Chromium for Playwright is installed in `%LOCALAPPDATA%\ms-playwright`. `init.sh` runs `npx playwright install chromium` every time; it's a no-op once installed.
- Cloud Run still runs the F04 revision (no database). **Don't redeploy before F11.**

## Next step
- **F11 is blocked** (session 12): step 8 of `docs/gcp-setup.md` isn't done. Steps 6 and 7 are: `streakly-db` is RUNNABLE (and billing), the `streakly` database and user exist, and `db-password` has version 1. Missing: the `streakly-api` and `streakly-web` service accounts, `roles/cloudsql.client` for `streakly-api`, and `roles/secretmanager.secretAccessor` on `db-password` for `streakly-api`. When the user says it's done, re-check read-only, set F11 back to `todo` and start it.
- **F11, Production database and full deploy.** It has `requires_human: true`. Prerequisite: steps 6–8 of `docs/gcp-setup.md` are done (Cloud SQL instance, database, user, `db-password` secret, service accounts), and the user approves each deploy command.
- At the start of F11, check the prerequisite with read-only `gcloud` commands (`sql instances list`, `secrets list`, `iam service-accounts list`). gcloud isn't on PATH in these sessions; call `%LOCALAPPDATA%\Google\Cloud SDK\google-cloud-sdk\bin\gcloud.cmd`. If anything is missing, tell the user exactly what, and set F11 to `blocked`.
- Cloud SQL bills while it exists, so the user should create it when F11 starts, not before.

## Files touched last session
- frontend/{package.json,package-lock.json,playwright.config.ts,eslint.config.mjs}, frontend/tests/e2e/{fixtures.ts,habits.spec.ts,streaks.spec.ts}, feature-list.json, progress.md, session-handoff.md

## Open issues / things noticed
- **E2E and the dev database:** the e2e suite runs against the same `streakly_db-data` volume as local development. Tests only touch habits with their own prefix and clean up, but a test killed mid-run can leave an `e2e …` habit behind. Delete it by hand.
- **Slow 502 locally when the api container is stopped:** the proxy answers 502 after ~10 s because Docker's DNS takes ~4 s to fail each lookup of `api`. Local only. A short timeout on `proxyRequest` (F02 code) would fix it if it matters.
- **Browser network log:** a `DELETE` or `PUT` 204 shows as `ERR_ABORTED` (the empty body is never read). Harmless.
- **Check-in loading:** the list loads every check-in ever, in one query. Fine for a single user.
- **Docker Desktop:** it's a per-user install (`%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe`) and doesn't start on its own after a restart.
- **Test contexts:** three Spring test contexts start three Postgres containers per run, about 3 s each.
- **Cloud Run:**
  - The Cloud Run API is public. Decide in F11 or F12.
  - The services use the default compute service account until F11.
- **Local data:** `init.sh` cleanup runs `docker compose --profile app down`, which also stops a `db` started by hand. Data stays in the volume.
- **Warnings, all harmless:**
  - npm 11 warns about the `esbuild` install script.
  - JDK 25 prints warnings from Spotless and Mockito.
  - Vitest prints "<Suspense> is an experimental feature" from `mountSuspended`.

## Human actions pending
- **For F11:** steps 6–8 of `docs/gcp-setup.md` (Cloud SQL instance, database and user, `db-password` secret, service accounts).
