#!/usr/bin/env bash
# Smoke test against a running instance of the app.
# Usage: scripts/smoke-test.sh [base-url]   (default http://localhost:8080)
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
EMAIL="smoke-$(date +%s)@example.com"

echo "Waiting for readiness at $BASE_URL ..."
for _ in $(seq 1 60); do
  if curl -fs "$BASE_URL/actuator/health/readiness" > /dev/null; then
    ready=1
    break
  fi
  sleep 2
done
[ "${ready:-0}" = 1 ] || { echo "App did not become ready"; exit 1; }

echo "Creating a user ..."
created=$(curl -fs -X POST "$BASE_URL/api/v1/users" \
  -H 'Content-Type: application/json' \
  -d "{\"firstName\":\"Smoke\",\"lastName\":\"Test\",\"email\":\"$EMAIL\",\"password\":\"123456\"}")
echo "$created" | grep -q "\"email\":\"$EMAIL\"" || { echo "Unexpected create response: $created"; exit 1; }
echo "$created" | grep -q '"password"' && { echo "Password leaked in response"; exit 1; }

echo "Listing users ..."
listed=$(curl -fs "$BASE_URL/api/v1/users")
echo "$listed" | grep -q "$EMAIL" || { echo "Created user missing from list: $listed"; exit 1; }

echo "Smoke test passed"
