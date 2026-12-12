#!/usr/bin/env bash
# =====================================================================
#  Adatbázis-mentés: pg_dump a futó "db" konténerből, tömörítve, dátummal.
#  Használat: scripts/backup-db.sh [célmappa] [megőrzés napokban]
#  Pl. cron:  30 2 * * * root /opt/parcelapi/repo/scripts/backup-db.sh /opt/parcelapi/backups
#  Visszaállítás: docs/05_security_ops/deploy_runbook.md "Visszaállítás mentésből"
# =====================================================================
set -euo pipefail

TARGET_DIR="${1:-./backups}"
RETENTION_DAYS="${2:-14}"
REPO_DIR="$(cd "$(dirname "$0")/.." && pwd)"
COMPOSE=(docker compose -f "$REPO_DIR/compose.yaml" -f "$REPO_DIR/compose.prod.yaml")

mkdir -p "$TARGET_DIR"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
FILE="$TARGET_DIR/parcelapi-$STAMP.sql.gz"

# A konténer saját környezeti változóit használja (jelszó nem kerül a parancssorba)
"${COMPOSE[@]}" exec -T db sh -c 'pg_dump --clean --if-exists -U "$POSTGRES_USER" -d "$POSTGRES_DB"' | gzip > "$FILE"

# Üres vagy sérült mentés ne maradjon "sikeresként"
if [[ ! -s "$FILE" ]] || ! gzip -t "$FILE"; then
  echo "HIBA: a mentés üres vagy sérült: $FILE" >&2
  rm -f "$FILE"
  exit 1
fi

find "$TARGET_DIR" -name 'parcelapi-*.sql.gz' -mtime +"$RETENTION_DAYS" -delete
echo "Mentés kész: $FILE ($(du -h "$FILE" | cut -f1))"
