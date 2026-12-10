# Session handoff

Overwritten at the end of every session. The next session reads this right after `progress.md`.

Last updated: 2026-12-11 (session 1, harness fixes)

## Current state
- Harness in place, no application code yet. Git repo initialised on `main`, no commits yet.
- `./init.sh` passes; only steps 0 (feature-list check) and 1 run, the rest wait for F01–F10.
- The gate now fails if a `done` feature's files are missing, and a run with `SKIP_*` switches is `PARTIAL` (exit 2), which never verifies a feature.
- A `done` feature needs an `evidence` string in `feature-list.json`; `scripts/check-feature-list.mjs` enforces it.

## Next step
- Start F01: generate the Spring Boot 4.1.x / Java 25 / Maven project in `backend/` (web, actuator, validation), add Spotless bound to `verify`, add a context test hitting `/actuator/health`.

## Files touched last session
- init.sh, scripts/check-feature-list.mjs, feature-list.json (rules text), AGENTS.md, CLAUDE.md, progress.md, .gitattributes, .claude/settings.json

## Open issues / things noticed
- Local Node is 22; init.sh requires Node 24 once `frontend/` exists (F02).
- `init.sh` cleanup runs `docker compose --profile app down`, which also stops a `db` started by hand with `docker compose up -d db`.
- `.claude/settings.json` permission rules load in the next Claude Code session, not the one that created them.

## Human actions pending
- GCP set-up (`docs/gcp-setup.md` steps 1–5) must be done before F04. Nothing local depends on F04, so if it's blocked, mark it blocked and continue with F05.
