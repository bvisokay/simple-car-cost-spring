-- Creates the database, one login role per service, and one schema per role.
-- Run once, with psql, as a PostgreSQL superuser:
--   psql -v ON_ERROR_STOP=1 -v cost_password=... -v insights_password=... -f init.sql
-- The services create their own tables (Flyway) when they start.

CREATE ROLE scc_cost LOGIN PASSWORD :'cost_password';
CREATE ROLE scc_insights LOGIN PASSWORD :'insights_password';

CREATE DATABASE simplecarcost;
REVOKE ALL ON DATABASE simplecarcost FROM PUBLIC;
GRANT CONNECT ON DATABASE simplecarcost TO scc_cost, scc_insights;

\connect simplecarcost
CREATE SCHEMA cost AUTHORIZATION scc_cost;
CREATE SCHEMA insights AUTHORIZATION scc_insights;
