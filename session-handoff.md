# Session handoff

Overwritten at the end of every session. The next session reads this right after `progress.md`.

Last updated: 2026-12-12 (session 15, F13 accounts done; all features done)

## Current state
- **All 13 features are done.** Streakly runs in production at https://streakly-web-osfsbtkmyq-ew.a.run.app on Cloud Run and Cloud SQL, deployed by GitHub Actions.
- **Accounts (F13):**
  - Email + password sign-up and login. Sessions are stored in Postgres by Spring Session, in an HttpOnly, SameSite=Lax, Secure `SESSION` cookie that lasts 30 days.
  - Each account sees only its own habits; another account's habit answers 404.
  - Signed-out visitors are redirected to `/login`.
  - The rules are in AGENTS.md "Accounts and sessions".
- **Production:** streakly-api-00005-rrq and streakly-web-00004-64n, both on image tag `698fc0b…`.
  - V2 deleted the one pre-accounts habit (the user's choice).
  - Two throwaway verification accounts exist: `smoke-20261212-d6694a69@example.test` and `smoke-20261212-540a7a15@example.test`. Delete them in Cloud SQL Studio if wanted (`delete from accounts where email like 'smoke-%@example.test'`).
- **Repo:** https://github.com/r1ne/streakly (public). `main` is protected by the "init.sh gate" check, for admins too. **Every change, including state-file commits, goes through a PR.**
- **CI and deploy:**
  - `ci.yml` runs `./init.sh` on PRs (about 3–5 minutes).
  - `deploy.yml` runs on push to `main`: gate, then push images tagged with the full SHA, deploy the api then the web app, and run the smoke test.
  - Commits that only touch `*.md`, `feature-list.json` or `.claude/` don't deploy.
- **Cloud SQL `streakly-db` is running** (the user restarted it on 2026-12-12). It bills while it runs. The app and deploys need it running; stop it with `--activation-policy=NEVER` (see docs/deploy.md).

## Next step
- **Start F14 (login rate limiting).** F14–F16 were added to `feature-list.json` on 2026-12-13, in this order: F14 login rate limiting, F15 change password and delete account, F16 proxy timeout.
- **Other candidates, not in the queue yet:**
  - make the API private behind an ID token
  - security headers (CSP and others)
  - dependency and image scanning in CI
  - structured logs, an uptime alert and a budget alert
  - mutation testing (PIT, Stryker)
  - axe accessibility checks in Playwright
  - password reset by email (out of scope while no email is sent)

## Files touched last session
- **Backend:**
  - `account/*`, `security/SecurityConfig`
  - habit and check-in services, controllers and repositories
  - `ApiExceptionHandler`, `application.yml`, `pom.xml`
  - V2 and V3 migrations
  - tests
- **Frontend:**
  - `useAuth`, `useHabits`, `middleware/auth.global.ts`
  - `utils/authRedirect.ts`, `utils/problem.ts`
  - `AuthForm`, `AccountMenu`, `pages/login|signup`, `app.vue`
  - unit and e2e tests
- **Other:** AGENTS.md, docs/deploy.md, scripts/smoke.sh, feature-list.json, progress.md, session-handoff.md.

## Open issues / things noticed
- **No login rate limiting.** Passwords can be guessed as fast as the API answers (bcrypt slows each try a little). Worth a feature before real users arrive.
- **E2E accounts pile up** in the local dev database (`e2e-…@example.test`). There's no "delete account" yet. Clear them with `delete from accounts where email like 'e2e-%@example.test'` (habits and check-ins cascade).
- **Don't roll the API back past F13:** older revisions can't insert habits without `account_id`. Fix forward (docs/deploy.md).
- **POST without a body in production** needs `Content-Length: 0`, or Google's front end answers 411. Browsers and the Nuxt proxy send it; bare `curl -X POST` doesn't.
- **Auth form:** one error message marks both fields invalid, even when only the password is wrong. Cosmetic.
- **Slow 502 locally when the api container is stopped:** the proxy answers 502 after ~10 s because Docker's DNS takes ~4 s to fail each lookup of `api`. Local only. A short timeout on `proxyRequest` would fix it.
- **Browser network log:** a `DELETE`, `PUT` or logout 204 shows as `ERR_ABORTED` (the empty body is never read). Harmless.
- **Docker Desktop:** it's a per-user install (`%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe`) and doesn't start on its own after a restart.
- **Test contexts:** several Spring test contexts each start a Postgres container (about 3 s each). MigrationV2IT starts one more for plain Flyway.
- **Cloud Run API is public.** That's safe now that habits need a session, but the web server could call the API with an ID token instead (`--no-allow-unauthenticated`).
- **Commit hygiene:** check what `git add -A` picks up before committing.
- **Public repo:** commit author emails are visible in the history.
- **gcloud from Git Bash or PowerShell on Windows** goes through cmd.exe: `&`, `>`, `<` and `|` inside arguments break it. Use files (`--env-vars-file`) or filters without those characters.
- **Local data:** `init.sh` cleanup runs `docker compose --profile app down`, which also stops a `db` started by hand. Data stays in the volume.
- **Warnings, all harmless:**
  - npm 11 warns about the `esbuild` install script.
  - JDK 25 prints warnings from Spotless and Mockito.
  - Vitest prints "<Suspense> is an experimental feature" from `mountSuspended`.

## Human actions pending
- None required.
- **Optional:**
  - delete the two `smoke-…@example.test` accounts in production
  - stop Cloud SQL when not using the app
