#!/usr/bin/env bash
# init.sh — the quality gate. Every session starts and ends with this.
#
# A step whose files don't exist yet is SKIPPED only while the feature that creates
# them is not "done" in feature-list.json. Once that feature is done, a missing file
# FAILS the gate, so deleting or renaming tests can't turn the gate green.
#
# Env switches (for quick local loops only):
#   SKIP_DOCKER_BUILD=1   skip image builds (and therefore e2e)
#   SKIP_E2E=1            skip the Playwright suite
# Either switch makes the result PARTIAL (exit code 2). A PARTIAL run never counts
# as verification for marking a feature done.
#
# The last line is a RESULT line. Copy it into progress.md and the feature's
# "evidence" field.
set -euo pipefail

cd "$(dirname "$0")"
ROOT="$PWD"

green()  { printf '\033[32m%s\033[0m\n' "$*"; }
yellow() { printf '\033[33m%s\033[0m\n' "$*"; }
red()    { printf '\033[31m%s\033[0m\n' "$*"; }
step()   { printf '\n== %s ==\n' "$*"; }

RAN=()       # steps that actually ran
NOT_YET=()   # skipped because the feature that creates them isn't done
FORCED=()    # skipped by an env switch -> PARTIAL

skip_not_yet() { yellow "SKIP: $2"; NOT_YET+=("$1"); }
skip_forced()  { yellow "SKIP (by switch): $2"; FORCED+=("$1"); }

STACK_STARTED=0
cleanup() {
  if [[ $STACK_STARTED -eq 1 ]]; then
    (cd "$ROOT" && docker compose --profile app down >/dev/null 2>&1) || true
  fi
}
trap cleanup EXIT
trap 'red "init.sh FAILED at line $LINENO"' ERR

need_major() { # need_major <name> <actual-major> <required-major>
  if [[ "$2" -lt "$3" ]]; then red "$1 $3+ required (found $2)"; exit 1; fi
}

step "0. Harness state"
command -v node >/dev/null || { red "node is required (the feature-list check and the frontend use it)"; exit 1; }
node scripts/check-feature-list.mjs
DONE=" $(node scripts/check-feature-list.mjs --print-done) "
is_done() { [[ "$DONE" == *" $1 "* ]]; }
# must_exist <feature> <what is missing>: fail if the feature that creates it is done.
must_exist() {
  if is_done "$1"; then
    red "$1 is done, but $2. The gate cannot skip this step."
    exit 1
  fi
}
RAN+=("harness")

HAS_BACKEND=0;  [[ -x backend/mvnw ]] && HAS_BACKEND=1
HAS_FRONTEND=0; [[ -f frontend/package.json ]] && HAS_FRONTEND=1

step "1. Toolchain"
if [[ $HAS_BACKEND -eq 1 ]]; then
  JAVA_MAJOR=$(java -XshowSettings:properties -version 2>&1 | awk -F'= ' '/java.specification.version/ {print $2}' | cut -d. -f1)
  need_major "Java" "${JAVA_MAJOR:-0}" 25
  green "java $JAVA_MAJOR"
fi
if [[ $HAS_FRONTEND -eq 1 ]]; then
  NODE_MAJOR=$(node -p 'process.versions.node.split(".")[0]')
  need_major "Node" "$NODE_MAJOR" 24
  green "node $NODE_MAJOR"
fi
if [[ $HAS_BACKEND -eq 1 || -f docker-compose.yml ]]; then
  docker info >/dev/null 2>&1 || { red "Docker must be running (Testcontainers and compose need it)"; exit 1; }
  green "docker ok"
fi
RAN+=("toolchain")

step "2. Backend: format check, unit and integration tests"
if [[ $HAS_BACKEND -eq 1 ]]; then
  (cd backend && ./mvnw -q -B verify)
  green "backend ok"
  RAN+=("backend")
else
  must_exist F01 "backend/mvnw is missing or not executable"
  skip_not_yet backend "no backend/mvnw yet (created in F01)"
fi

step "3. Frontend: lint, typecheck, unit tests, build"
if [[ $HAS_FRONTEND -eq 1 ]]; then
  (
    cd frontend
    npm ci --no-audit --no-fund --loglevel=error
    npm run -s lint
    npm run -s typecheck
    npm run -s test:unit
    npm run -s build >/dev/null
  )
  green "frontend ok"
  RAN+=("frontend")
else
  must_exist F02 "frontend/package.json is missing"
  skip_not_yet frontend "no frontend/package.json yet (created in F02)"
fi

step "4. Container images"
BUILT_IMAGES=0
if [[ "${SKIP_DOCKER_BUILD:-0}" == "1" ]]; then
  skip_forced images "SKIP_DOCKER_BUILD=1"
elif [[ -f backend/Dockerfile && -f frontend/Dockerfile && -f docker-compose.yml ]]; then
  docker build -q -t streakly-api:local backend >/dev/null
  docker build -q -t streakly-web:local frontend >/dev/null
  BUILT_IMAGES=1
  green "images build"
  RAN+=("images")
else
  must_exist F03 "backend/Dockerfile, frontend/Dockerfile or docker-compose.yml is missing"
  skip_not_yet images "Dockerfiles not present yet (created in F03)"
fi

step "5. End-to-end tests"
HAS_E2E=0; compgen -G "frontend/tests/e2e/*.spec.ts" >/dev/null && HAS_E2E=1
if [[ "${SKIP_E2E:-0}" == "1" ]]; then
  skip_forced e2e "SKIP_E2E=1"
elif [[ "${SKIP_DOCKER_BUILD:-0}" == "1" ]]; then
  skip_forced e2e "SKIP_DOCKER_BUILD=1 (e2e needs the images)"
elif [[ $HAS_E2E -eq 0 ]]; then
  must_exist F10 "frontend/tests/e2e has no *.spec.ts files"
  skip_not_yet e2e "no e2e specs yet (created in F10)"
elif [[ $BUILT_IMAGES -eq 0 ]]; then
  must_exist F10 "the images were not built"
  skip_not_yet e2e "e2e specs exist but images are not built yet (F03)"
else
  docker compose --profile app up -d --wait
  STACK_STARTED=1
  (
    cd frontend
    npx playwright install chromium >/dev/null
    BASE_URL="${BASE_URL:-http://localhost:3000}" npx playwright test
  )
  green "e2e ok"
  RAN+=("e2e")
fi

STAMP="$(date -u +%Y-%m-%dT%H:%MZ)"
REV="$(git rev-parse --short HEAD 2>/dev/null || echo no-commit)"
printf '\n'
if [[ ${#FORCED[@]} -gt 0 ]]; then
  yellow "init.sh PARTIAL: steps skipped by switch. This run does not verify a feature."
  echo "RESULT: PARTIAL | ran: ${RAN[*]} | skipped by switch: ${FORCED[*]} | not built yet: ${NOT_YET[*]:-none} | $STAMP | $REV"
  exit 2
fi
green "init.sh PASSED"
echo "RESULT: PASSED | ran: ${RAN[*]} | not built yet: ${NOT_YET[*]:-none} | $STAMP | $REV"
