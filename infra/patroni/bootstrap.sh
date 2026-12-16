#!/bin/sh
set -eu
psql -v ON_ERROR_STOP=1 -v password="$APP_PASSWORD" "$1" <<'SQL'
CREATE USER tracker PASSWORD :'password';
CREATE DATABASE tracker OWNER tracker;
SQL
