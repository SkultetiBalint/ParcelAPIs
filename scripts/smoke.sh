#!/usr/bin/env bash
# =====================================================================
#  ParcelAPI füstteszt a TELJES, futó rendszeren (web → gateway → backend → DB).
#  Használat: ./scripts/smoke.sh [alap_url]
#    helyben (docker compose up):  ./scripts/smoke.sh http://localhost:8080
#    élesben:                      ./scripts/smoke.sh https://parcelapi.example.hu
#  A demó profil fiókjait használja (SMOKE_ADMIN_* / SMOKE_CLIENT_* felülírja).
#  Kilépési kód: 0 = minden ellenőrzés sikeres, 1 = legalább egy hibás.
# =====================================================================
set -uo pipefail

BASE_URL="${1:-http://localhost:8080}"
API="$BASE_URL/gateway-api/v1"
ADMIN_USER="${SMOKE_ADMIN_USER:-admin}"
ADMIN_PASSWORD="${SMOKE_ADMIN_PASSWORD:-Admin123!}"
CLIENT_USER="${SMOKE_CLIENT_USER:-anna}"
CLIENT_PASSWORD="${SMOKE_CLIENT_PASSWORD:-Client123!}"

PASS=0
FAIL=0

check() {
  local label="$1" expected="$2" actual="$3"
  if [[ "$actual" == "$expected" ]]; then
    echo "  ✓ $label (HTTP $actual)"
    PASS=$((PASS + 1))
  else
    echo "  ✗ $label – várt: $expected, kapott: $actual"
    FAIL=$((FAIL + 1))
  fi
}

status() { curl -s -o /dev/null -w "%{http_code}" "$@" || echo "000"; }

# A böngésző minden POST kéréshez Origin fejlécet küld; a füstteszt is így tesz, hogy a gateway
# CORS-beállításának hibája (403 a saját originről) itt is kiderüljön.
login() {
  curl -s -X POST "$API/auth/login" -H "Content-Type: application/json" -H "Origin: $BASE_URL" \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p'
}

echo "── ParcelAPI füstteszt: $BASE_URL ──"

check "Felület (index.html)" 200 "$(status "$BASE_URL/")"
check "SPA útvonal közvetlen megnyitása" 200 "$(status "$BASE_URL/parcels")"
check "Publikus statisztika" 200 "$(status "$API/public/stats/active-apm-count")"
check "Token nélkül védett végpont" 401 "$(status "$API/parcels")"
check "Hibás bejelentkezés" 401 "$(status -X POST "$API/auth/login" -H 'Content-Type: application/json' -H "Origin: $BASE_URL" -d '{"username":"admin","password":"rossz-jelszo"}')"
check "Hiányos bejelentkezési adat" 400 "$(status -X POST "$API/auth/login" -H 'Content-Type: application/json' -H "Origin: $BASE_URL" -d '{"username":""}')"

ADMIN_TOKEN="$(login "$ADMIN_USER" "$ADMIN_PASSWORD")"
if [[ -n "$ADMIN_TOKEN" ]]; then
  echo "  ✓ Admin bejelentkezés (token)"
  PASS=$((PASS + 1))
  check "Dashboard (admin)" 200 "$(status -H "Authorization: Bearer $ADMIN_TOKEN" "$API/dashboard/summary")"
  check "Csomaglista (admin)" 200 "$(status -H "Authorization: Bearer $ADMIN_TOKEN" "$API/parcels")"
  check "Nem létező csomag" 404 "$(status -H "Authorization: Bearer $ADMIN_TOKEN" "$API/parcels/999999999")"
  check "Validációs hiba (érvénytelen csomag)" 400 "$(status -X POST -H "Authorization: Bearer $ADMIN_TOKEN" -H 'Content-Type: application/json' -d '{"parcelNumber":"x"}' "$API/parcels")"
else
  echo "  ✗ Admin bejelentkezés nem adott tokent"
  FAIL=$((FAIL + 1))
fi

CLIENT_TOKEN="$(login "$CLIENT_USER" "$CLIENT_PASSWORD")"
if [[ -n "$CLIENT_TOKEN" ]]; then
  echo "  ✓ Ügyfél bejelentkezés (token)"
  PASS=$((PASS + 1))
  check "Ügyfél: saját csomagok" 200 "$(status -H "Authorization: Bearer $CLIENT_TOKEN" "$API/parcels")"
  check "Ügyfél: ügyféllista tiltott" 403 "$(status -H "Authorization: Bearer $CLIENT_TOKEN" "$API/clients")"
else
  echo "  ✗ Ügyfél bejelentkezés nem adott tokent"
  FAIL=$((FAIL + 1))
fi

check "Belső végpont kívülről nem érhető el" 404 "$(status "$BASE_URL/gateway-api/actuator/env")"

echo
echo "Eredmény: $PASS sikeres, $FAIL hibás"
[[ "$FAIL" -eq 0 ]]
