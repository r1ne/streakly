# Session handoff

Overwritten at the end of every session. The next session reads this right after `progress.md`.

Last updated: 2026-12-11 (session 8, F07 done)

## Current state
- F01–F07 done. The backend is feature-complete per the AGENTS.md contract:
  - habits CRUD
  - idempotent check-in PUT/DELETE
  - streaks in `GET /api/habits?today=`
  - every error is a ProblemDetail
- `./init.sh` passes with steps 0–4 and 77 backend tests. Only e2e waits, for F10.
- Cloud Run still runs the F04 revision. **Don't redeploy the API before F11** (it needs a database).

## Next step
- **F08, Frontend: manage habits.**
  - The main page lists habits, fetched server-side with `useFetch` on first load.
  - Add a form to create a habit, inline rename, and delete with a confirmation step.
  - Send the browser's local date as `today`. Remember the SSR render runs on the server, so decide how the first-load `today` is derived (for example, a cookie or a client refetch) and note it.
  - Plain Vue with scoped CSS; no UI library.
- **API facts the UI needs:**
  - `POST /api/habits` → 201 `{id,name,createdAt}`.
  - 400 ProblemDetail with `title`/`detail`, for example "Name must not be blank." or "Name must be at most 60 characters.".
  - `PATCH` → 200.
  - `DELETE` → 204, or 404 if the habit is gone.
  - List items: `{id,name,createdAt,currentStreak,longestStreak,last7Days:[{day,done}]}`.

## Files touched last session
- backend/src/main/java/dev/streakly/{streak,checkin}/*, habit/HabitService.java, web/ApiExceptionHandler.java, StreaklyApiApplication.java; backend/src/test/java/dev/streakly/{streak/StreakCalculatorTest,checkin/FutureDayRuleTest,checkin/CheckInApiIT}.java; feature-list.json, progress.md, session-handoff.md

## Open issues / things noticed
- **Check-in loading:** the list loads every check-in ever, in one query. That's fine for a single user; it could be limited to the days that matter if it ever grows.
- **Docker Desktop:** it's a per-user install (`%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe`) and doesn't start on its own after a restart. Start it before the gate.
- **Test contexts:** three Spring test contexts start three Postgres containers per run, about 3 s each.
- **Cloud Run:**
  - The Cloud Run API is public. Decide in F11 or F12.
  - Both Cloud Run services use the default compute service account until F11.
- **gcloud:** it isn't on PATH in Claude sessions started before it was installed. Restart the Claude app, or call `%LOCALAPPDATA%\Google\Cloud SDK\google-cloud-sdk\bin\gcloud.cmd`.
- **Local data:** `init.sh` cleanup runs `docker compose --profile app down`, which also stops a `db` started by hand. Data stays in the `streakly_db-data` volume.
- **Warnings, both harmless:**
  - npm 11 warns that the `esbuild` install script isn't approved.
  - JDK 25 prints warnings from Spotless and Mockito.

## Human actions pending
- None for F08–F10. GCP steps 6–8 of `docs/gcp-setup.md` are needed before F11 (Cloud SQL bills while it exists, so create it when F11 starts).
