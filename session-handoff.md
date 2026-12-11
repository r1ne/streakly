# Session handoff

Overwritten at the end of every session. The next session reads this right after `progress.md`.

Last updated: 2026-12-11 (session 6, F05 done)

## Current state
- F01–F05 done. The backend has Flyway (V1: `habits`, `check_ins` with unique `(habit_id, day)` and cascade delete), JPA with `ddl-auto=validate`, and Postgres. There are no entities yet.
- Integration tests are `*IT` classes run by failsafe in `./mvnw verify`, against Testcontainers `postgres:16-alpine` via `TestcontainersConfiguration` (`@Import` it in each `@SpringBootTest`).
- Datasource: `SPRING_DATASOURCE_*` env vars (compose `api`, later Cloud Run) or the `local` profile, which `./mvnw spring-boot:run` uses automatically and which needs `docker compose up -d db`.
- `/actuator/health` shows component statuses, including `db`.
- `./init.sh` passes with steps 0–4. Only e2e waits, for F10.
- Cloud Run still runs the F04 revision (`7b45929`, no database). **Don't redeploy the API before F11**: the current code needs a datasource and won't start without one.

## Next step
- F06: habits API (POST, GET `?today=`, PATCH, DELETE) per the AGENTS.md contract, with errors as ProblemDetail. Add the `Habit` entity and repository in `habit/`; the list returns streak 0 and `last7Days` all false until F07. Every endpoint needs an integration test (MockMvc or RestClient) on Testcontainers.
- Optional, discussed with the user: a JSON 404 for unknown paths such as `/` instead of Spring's Whitelabel page, fitting F06's ProblemDetail work.

## Files touched last session
- backend/pom.xml, backend/src/main/resources/application.yml, application-local.yml, db/migration/V1__create_habits_and_check_ins.sql, backend/src/test/java/dev/streakly/{TestcontainersConfiguration, HealthEndpointIT, SchemaIT}.java (HealthEndpointTest removed), docker-compose.yml, AGENTS.md, feature-list.json, progress.md, session-handoff.md

## Open issues / things noticed
- The Cloud Run API is public (`--allow-unauthenticated`). It could be made private later; decide in F11 or F12.
- Both Cloud Run services use the default compute service account until F11.
- Two Spring test contexts (random-port web and plain) start two Postgres containers per run; fine for now. Using one context style in F06 keeps it at one.
- gcloud isn't on PATH in Claude sessions started before it was installed; restart the Claude app, or call `%LOCALAPPDATA%\Google\Cloud SDK\google-cloud-sdk\bin\gcloud.cmd`.
- `init.sh` cleanup runs `docker compose --profile app down`, which also stops a `db` started by hand. Data stays in the `streakly_db-data` volume.
- npm 11 warns that `esbuild`'s install script isn't approved. Builds work without it.
- JDK 25 warnings during backend tests (Spotless `sun.misc.Unsafe`; Mockito self-attach). Harmless today.

## Human actions pending
- None for F06–F10. GCP steps 6–8 of `docs/gcp-setup.md` (Cloud SQL, secret, service accounts) are needed before F11. Cloud SQL bills while it exists, so create it when F11 starts.
