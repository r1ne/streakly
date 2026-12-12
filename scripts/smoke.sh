#!/usr/bin/env bash
# smoke.sh <api-url> <web-url>
# Post-deploy smoke test. Exits 0 only when:
#   - the API's /actuator/health is UP, with the database UP
#   - the web app's /api/health (proxied to the API) is UP
#   - the web app's login page renders "Backend: up" (/ redirects there when signed out)
#   - the habits API refuses a request without a session (401)
# Retries for about two minutes to ride out cold starts, then fails.
set -uo pipefail

api="${1:?usage: smoke.sh <api-url> <web-url>}"
web="${2:?usage: smoke.sh <api-url> <web-url>}"
attempts="${SMOKE_ATTEMPTS:-12}"
delay="${SMOKE_DELAY:-10}"

check() { # check <label> <url> <fixed string that must appear>
  local body
  body="$(curl -fsS --max-time 20 "$2" 2>&1)" || { echo "  $1: request failed: ${body:0:200}"; return 1; }
  if [[ "$body" != *"$3"* ]]; then echo "  $1: missing '$3' in: ${body:0:200}"; return 1; fi
  echo "  $1: ok"
}

check_status() { # check_status <label> <url> <expected HTTP status>
  local code
  code="$(curl -sS -o /dev/null -w '%{http_code}' --max-time 20 "$2" 2>&1)"
  if [[ "$code" != "$3" ]]; then echo "  $1: expected HTTP $3, got $code"; return 1; fi
  echo "  $1: ok"
}

for ((i = 1; i <= attempts; i++)); do
  echo "smoke test, attempt $i/$attempts"
  if check "api health"    "$api/actuator/health" '"status":"UP"' &&
     check "api database"  "$api/actuator/health" '"db":{"status":"UP"}' &&
     check "web health"    "$web/api/health"      '"status":"UP"' &&
     check "web login page" "$web/login"         'Backend: up' &&
     check_status "habits need a login" "$web/api/habits?today=2026-01-01" 401; then
    echo "smoke test PASSED"
    exit 0
  fi
  ((i < attempts)) && sleep "$delay"
done
echo "smoke test FAILED after $attempts attempts"
exit 1
