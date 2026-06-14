#!/usr/bin/env bash
# =====================================================================
#  ParcelAPI smoke teszt — egyszerű bash / curl változat
#  Használat: ./scripts/smoke.sh [base_url] [gateway_url]
#  Pl.:       ./scripts/smoke.sh http://localhost:8081 http://localhost:8082
#  CI-ben:    ./scripts/smoke.sh "$APP_URL" "$GATEWAY_URL"
# =====================================================================
set -euo pipefail

BASE_URL="${1:-http://localhost:8081}"
GATEWAY_URL="${2:-http://localhost:8082}"

PASS=0
FAIL=0

assert_status() {
  local label="$1"
  local expected="$2"
  local actual="$3"
  if [[ "$actual" == "$expected" ]]; then
    echo "  ✓ $label (HTTP $actual)"
    PASS=$((PASS + 1))
  else
    echo "  ✗ $label — várt: $expected, kapott: $actual"
    FAIL=$((FAIL + 1))
  fi
}

echo "── ParcelAPI smoke teszt ──"
echo "Backend:  $BASE_URL"
echo "Gateway:  $GATEWAY_URL"
echo

# 1) Backend health
status=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/actuator/health" || echo "000")
assert_status "Backend /actuator/health" 200 "$status"

# 2) OpenAPI dokumentum
status=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/v3/api-docs" || echo "000")
assert_status "Backend /v3/api-docs" 200 "$status"

# 3) Gateway login + token kinyerés
login_response=$(curl -s -X POST "$GATEWAY_URL/gateway-api/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"username":"apiuser","password":"apipass"}' || echo '{}')

token=$(echo "$login_response" | grep -o '"token":"[^"]*"' | cut -d'"' -f4 || echo "")
if [[ -n "$token" ]]; then
  echo "  ✓ Gateway login sikeres (token kinyerve)"
  PASS=$((PASS + 1))
else
  echo "  ✗ Gateway login nem adott vissza tokent"
  FAIL=$((FAIL + 1))
fi

# 4) Hitelesített dashboard
if [[ -n "$token" ]]; then
  status=$(curl -s -o /dev/null -w "%{http_code}" \
    -H "Authorization: Bearer $token" \
    "$GATEWAY_URL/gateway-api/dashboard/summary" || echo "000")
  assert_status "Hitelesített dashboard endpoint" 200 "$status"
fi

# 5) Validációs hiba (400 várt)
status=$(curl -s -o /dev/null -w "%{http_code}" -X POST \
  "$GATEWAY_URL/gateway-api/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"username":"","password":""}' || echo "000")
assert_status "Validációs hiba (400 várt)" 400 "$status"

echo
echo "Eredmény: $PASS sikeres, $FAIL sikertelen"
[[ $FAIL -eq 0 ]] && exit 0 || exit 1
