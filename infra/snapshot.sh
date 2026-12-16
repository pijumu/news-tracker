#!/bin/sh
set -eu
cd "$(dirname "$0")"

primary() {
  for node in db1 db2 db3; do
    if [ "$(docker compose exec -T "$node" psql -Atc 'SELECT NOT pg_is_in_recovery()' 2>/dev/null)" = t ]; then
      echo "$node"
      return
    fi
  done
  echo 'Нет доступного primary' >&2
  exit 1
}

run() {
  docker compose exec -T "$leader" "$@"
}

leader=$(primary)
case "${1:-}" in
  backup)
    umask 077
    mkdir -p backups
    path="backups/tracker-$(date -u +%Y%m%dT%H%M%SZ).dump"
    run pg_dump --format=custom tracker > "$path.partial"
    run pg_restore --list < "$path.partial" > /dev/null
    mv "$path.partial" "$path"
    echo "infra/$path"
    ;;
  restore)
    file=${2#infra/}
    database="restore_$(date -u +%Y%m%d_%H%M%S)"
    run pg_restore --list < "$file" > /dev/null
    run createdb -O tracker "$database"
    run pg_restore --exit-on-error --single-transaction -d "$database" < "$file"
    run psql -d "$database" -c 'SELECT current_database(), (SELECT count(*) FROM candles) AS candles, (SELECT count(*) FROM articles) AS articles, (SELECT count(*) FROM bookmarks) AS bookmarks'
    ;;
  *) echo 'Usage: infra/snapshot.sh backup | restore infra/backups/<file>.dump' >&2; exit 2 ;;
esac
