#!/usr/bin/env bash
# =====================================================================
#  Visszaállítás mentésből (a scripts/backup-db.sh kimenetéből).
#  Használat: scripts/restore-db.sh <parcelapi-ÉÉÉÉHHNNTÓÓPPMMZ.sql.gz>
#  Leállítja az alkalmazást (az adatbázis fut tovább), visszatölti a mentést,
#  majd újraindítja a rendszert, és megvárja, hogy minden konténer egészséges legyen.
#  A mentés --clean --if-exists módban készül: a visszatöltés a meglévő táblákat
#  eldobja és újra létrehozza, tehát a mentés utáni adatok elvesznek.
#  Alapból az éles Compose-fájlokkal dolgozik; más környezetben (pl. CI) a COMPOSE_FILE
#  változóval adható meg, melyik fájlokat használja.
# =====================================================================
set -euo pipefail

FILE="${1:?Add meg a mentésfájlt: scripts/restore-db.sh <parcelapi-....sql.gz>}"
REPO_DIR="$(cd "$(dirname "$0")/.." && pwd)"
if [[ -n "${COMPOSE_FILE:-}" ]]; then
  COMPOSE=(docker compose)
else
  COMPOSE=(docker compose -f "$REPO_DIR/compose.yaml" -f "$REPO_DIR/compose.prod.yaml")
fi

if [[ ! -s "$FILE" ]] || ! gzip -t "$FILE"; then
  echo "HIBA: a mentés nem található, üres vagy sérült: $FILE" >&2
  exit 1
fi

"${COMPOSE[@]}" stop parcel-api gateway web
# ON_ERROR_STOP: az első SQL-hibánál megáll, így félig visszatöltött adatbázis nem marad "sikeresként"
gunzip -c "$FILE" | "${COMPOSE[@]}" exec -T db sh -c 'psql -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
"${COMPOSE[@]}" up -d --wait
echo "Visszaállítás kész: $FILE"
