FROM postgres:17-trixie
RUN apt-get update && apt-get install -y --no-install-recommends patroni python3-etcd python3-psycopg2 \
    && rm -rf /var/lib/apt/lists/* \
    && install -d -o postgres -g postgres /var/lib/patroni
COPY patroni.yml /etc/patroni.yml
# Patroni passes the superuser connection string after initializing a new cluster.
COPY --chmod=0755 <<'BOOTSTRAP' /usr/local/bin/bootstrap
#!/bin/sh
set -eu
psql -v ON_ERROR_STOP=1 -v password="$APP_PASSWORD" "$1" <<'SQL'
CREATE USER tracker PASSWORD :'password';
CREATE DATABASE tracker OWNER tracker;
SQL
BOOTSTRAP
USER postgres
ENTRYPOINT ["patroni", "/etc/patroni.yml"]
