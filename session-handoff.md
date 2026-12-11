# Session handoff

Overwritten at the end of every session. The next session reads this right after `progress.md`.

Last updated: 2026-12-11 (session 14, F12 done; all features done)

## Current state
- **All 12 features are done.** Streakly runs in production at https://streakly-web-osfsbtkmyq-ew.a.run.app on Cloud Run and Cloud SQL, deployed by GitHub Actions.
- **Repo:** https://github.com/r1ne/streakly (public). `main` is protected: the "init.sh gate" check must pass, for admins too. **Every change, including state-file commits, goes through a PR.**
- **CI:** `ci.yml` runs `./init.sh` on PRs (about 4.5 minutes).
- **Deploy:** `deploy.yml` runs on push to `main`: gate, then push images tagged with the full SHA, deploy the api then the web app, and smoke-test (about 5 minutes). Commits that only touch `*.md`, `feature-list.json` or `.claude/` don't deploy.
- **Production:** streakly-api-00004-cq7 and streakly-web-00003-4fw, both on image tag `5fc677b…`. The manual deploy in `docs/deploy.md` remains the fallback.
- Cloud SQL `streakly-db` was left running at the user's request. It bills while it runs.

## Next step
- No feature is left in `feature-list.json`. New work starts by adding features there (with `acceptance` and `verification`).
- **Candidates from the open issues below:**
  - make the API private and have the web server call it with an ID token
  - add a short timeout to the proxy
  - stop Cloud SQL when it isn't needed
- **Working on a branch now:** `git switch -c <branch>`, commit, `git push -u origin <branch>`, `gh pr create`, wait for "init.sh gate", then `gh pr merge --squash`.

## Files touched last session
- .github/actions/gate/action.yml, .github/workflows/{ci.yml,deploy.yml}, scripts/smoke.sh, init.sh (mode only), docs/deploy.md, feature-list.json, progress.md, session-handoff.md

## Open issues / things noticed
- **E2E and the dev database:** the e2e suite runs against the same `streakly_db-data` volume as local development. Tests only touch habits with their own prefix and clean up, but a test killed mid-run can leave an `e2e …` habit behind. Delete it by hand.
- **Slow 502 locally when the api container is stopped:** the proxy answers 502 after ~10 s because Docker's DNS takes ~4 s to fail each lookup of `api`. Local only. A short timeout on `proxyRequest` (F02 code) would fix it if it matters.
- **Browser network log:** a `DELETE` or `PUT` 204 shows as `ERR_ABORTED` (the empty body is never read). Harmless.
- **Check-in loading:** the list loads every check-in ever, in one query. Fine for a single user.
- **Docker Desktop:** it's a per-user install (`%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe`) and doesn't start on its own after a restart.
- **Test contexts:** three Spring test contexts start three Postgres containers per run, about 3 s each.
- **Cloud Run API is public.** The web server could call it with an ID token instead (`--no-allow-unauthenticated`). Not done yet.
- **Commit hygiene:** check what `git add -A` picks up before committing. In F11, a stray empty file from a cmd.exe redirect (`>=ERROR)`) got committed and pushed.
- **Public repo:** commit author emails are visible in the history. For future commits the user may switch to their GitHub no-reply address.
- **gcloud from Git Bash or PowerShell on Windows** goes through cmd.exe: `&`, `>`, `<` and `|` inside arguments break it. Use files (`--env-vars-file`) or filters without those characters.
- **Local data:** `init.sh` cleanup runs `docker compose --profile app down`, which also stops a `db` started by hand. Data stays in the volume.
- **Warnings, all harmless:**
  - npm 11 warns about the `esbuild` install script.
  - JDK 25 prints warnings from Spotless and Mockito.
  - Vitest prints "<Suspense> is an experimental feature" from `mountSuspended`.

## Human actions pending
- None. Optional: stop Cloud SQL when not using the app (`gcloud sql instances patch streakly-db --activation-policy=NEVER`).
