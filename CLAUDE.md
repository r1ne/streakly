# CLAUDE.md

@AGENTS.md

## Claude Code specifics

- Use plan mode for any feature that touches more than three files: propose the plan, then implement.
- Run `./init.sh` yourself before saying a feature is finished. Its `RESULT:` line goes into `progress.md` and the feature's `evidence` field; also paste it into your final message.
- When you start servers or containers in the background for testing, stop the ones you started when you're done.
- Never use `--no-verify`, `-DskipTests`, `test.skip`, `@Disabled` or `.only` to make the gate pass. `SKIP_E2E` / `SKIP_DOCKER_BUILD` are for quick loops only: they make the result `PARTIAL`, which never verifies a feature.
- The first Maven and npm runs are slow while dependencies download. That is expected; don't "fix" it.
