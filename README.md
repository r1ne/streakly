# Streakly — harness starter kit

A small habit tracker (Nuxt 4 + Spring Boot + Postgres on Cloud Run), built by
Claude Code one verified feature at a time.

## Prerequisites on your machine

- Java 25 (e.g. Temurin)
- Node 24 LTS
- Docker Desktop (or Docker Engine), running
- Git, and later the gcloud CLI (see `docs/gcp-setup.md`)

## How to start

1. Unzip into a folder and initialise git:
   ```bash
   cd streakly && chmod +x init.sh && git init && git add . && git commit -m "Harness set-up"
   ```
2. Optional: install the harness-creator skill and have it review this harness:
   ```bash
   npx skills add walkinglabs/learn-harness-engineering --skill harness-creator
   ```
   Then in Claude Code: *"Use harness-creator to assess this harness and list the top fixes."*
3. Start Claude Code in the folder and paste the kickoff prompt below.
4. In parallel, work through `docs/gcp-setup.md` steps 1–5 before the agent reaches F04.

## Kickoff prompt (use it every session)

```
Follow the "Start of every session" steps in AGENTS.md. Tell me which feature you
picked and your plan, then implement it. Finish with the "End of every session" steps.
```

Start a fresh Claude Code session for each feature. The handoff files carry the state.

## Feature map

| ID  | Feature                              | Layer            | Needs you        |
|-----|--------------------------------------|------------------|------------------|
| F01 | Backend skeleton + gate              | backend, QA      |                  |
| F02 | Frontend skeleton + API proxy        | frontend, QA     |                  |
| F03 | Dockerfiles + docker compose         | DevOps           |                  |
| F04 | Hello-world deploy to Cloud Run      | DevOps           | GCP steps 1–5    |
| F05 | Database + schema                    | database         |                  |
| F06 | Habits API                           | backend          |                  |
| F07 | Check-ins + streaks                  | backend, DB      |                  |
| F08 | UI: manage habits                    | frontend         |                  |
| F09 | UI: weekly grid + streaks            | frontend         |                  |
| F10 | End-to-end tests                     | QA               |                  |
| F11 | Cloud SQL + full deploy              | DevOps, DB       | GCP steps 6–8    |
| F12 | CI/CD                                | DevOps, QA       | GCP step 9       |

## Files

| File                  | Purpose                                         |
|-----------------------|-------------------------------------------------|
| `CLAUDE.md`           | Loaded by Claude Code; imports AGENTS.md        |
| `AGENTS.md`           | Rules, stack, API contract, session lifecycle   |
| `feature-list.json`   | Ordered work queue with acceptance + checks     |
| `init.sh`             | Quality gate: backend, frontend, images, e2e    |
| `progress.md`         | Append-only session log                         |
| `session-handoff.md`  | Where the last session stopped                  |
| `docs/gcp-setup.md`   | Your one-time cloud set-up                      |
