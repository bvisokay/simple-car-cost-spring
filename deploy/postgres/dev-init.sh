#!/bin/sh
# Development only: the postgres container runs this once, when its volume is empty.
set -e
psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres \
  -v cost_password="$COST_DB_PASSWORD" -v insights_password="$INSIGHTS_DB_PASSWORD" \
  -f /init/init.sql
