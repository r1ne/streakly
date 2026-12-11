# Session handoff

Overwritten at the end of every session. The next session reads this right after `progress.md`.

Last updated: 2026-12-11 (session 13, F11 done)

## Current state
- F01–F11 done. Production runs the full app on Cloud Run with Cloud SQL, at image `96df386`:
  - web https://streakly-web-osfsbtkmyq-ew.a.run.app (revision streakly-web-00002-d6c, service account streakly-web@)
  - api https://streakly-api-osfsbtkmyq-ew.a.run.app (revision streakly-api-00003-wrq, service account streakly-api@)
- **Prod config:** the API gets `SPRING_DATASOURCE_URL` (Cloud SQL connector) and `_USERNAME` from an env-vars file, and `SPRING_DATASOURCE_PASSWORD` from Secret Manager (`db-password:latest`). `docs/deploy.md` has the exact commands.
- **Cloud SQL bills while it runs.** It was left RUNNABLE at the end of session 13 unless the user stopped it. Stop and start commands are in `docs/deploy.md`.
- `./init.sh` passes all steps: backend (78 tests), frontend (47 Vitest), images, e2e (6 Playwright).
- Prod data: empty at the end of session 13 (test habits deleted).

## Next step
- **F12, CI/CD pipeline.** It has `requires_human: true`. Prerequisite: step 9 of `docs/gcp-setup.md` (Workload Identity Federation for GitHub) is done and the repo is on GitHub.
- At the start of F12, check read-only: `git remote -v` shows a GitHub remote, and `gcloud iam workload-identity-pools list --location=global` shows the pool. If either is missing, tell the user exactly what, and set F12 to `blocked`.
- **The deploy workflow will run on Linux,** so the URL can go through `--set-env-vars` there (the `&` problem is Windows-only), but the env-vars file works everywhere. Keep `--service-account` and `--set-secrets` exactly as in `docs/deploy.md`.
- **e2e in CI:** `init.sh` needs Docker, Java 25 and Node 24. ubuntu-latest has Docker.

## Files touched last session
- backend/{pom.xml,src/main/resources/application.yml,src/test/java/dev/streakly/CloudSqlConnectorTest.java}, frontend/tests/e2e/habits.spec.ts, docs/deploy.md, feature-list.json, progress.md, session-handoff.md

## Open issues / things noticed
- **E2E and the dev database:** the e2e suite runs against the same `streakly_db-data` volume as local development. Tests only touch habits with their own prefix and clean up, but a test killed mid-run can leave an `e2e …` habit behind. Delete it by hand.
- **Slow 502 locally when the api container is stopped:** the proxy answers 502 after ~10 s because Docker's DNS takes ~4 s to fail each lookup of `api`. Local only. A short timeout on `proxyRequest` (F02 code) would fix it if it matters.
- **Browser network log:** a `DELETE` or `PUT` 204 shows as `ERR_ABORTED` (the empty body is never read). Harmless.
- **Check-in loading:** the list loads every check-in ever, in one query. Fine for a single user.
- **Docker Desktop:** it's a per-user install (`%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe`) and doesn't start on its own after a restart.
- **Test contexts:** three Spring test contexts start three Postgres containers per run, about 3 s each.
- **Cloud Run API is public.** The web server could call it with an ID token instead (`--no-allow-unauthenticated`). Decide in F12 or later.
- **gcloud from Git Bash or PowerShell on Windows** goes through cmd.exe: `&`, `>`, `<` and `|` inside arguments break it. Use files (`--env-vars-file`) or filters without those characters.
- **Local data:** `init.sh` cleanup runs `docker compose --profile app down`, which also stops a `db` started by hand. Data stays in the volume.
- **Warnings, all harmless:**
  - npm 11 warns about the `esbuild` install script.
  - JDK 25 prints warnings from Spotless and Mockito.
  - Vitest prints "<Suspense> is an experimental feature" from `mountSuspended`.

## Human actions pending
- **For F12:** step 9 of `docs/gcp-setup.md` (Workload Identity Federation for GitHub) and pushing the repo to GitHub.
- **Cost:** stop Cloud SQL when not using the app (`gcloud sql instances patch streakly-db --activation-policy=NEVER`).
