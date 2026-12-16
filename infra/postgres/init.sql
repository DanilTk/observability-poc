-- "orders" is created by POSTGRES_DB; each service owns its own database.
CREATE DATABASE notifications;

-- per-statement stats for the Postgres dashboard (needs shared_preload_libraries, set in docker-compose)
\connect orders
CREATE EXTENSION IF NOT EXISTS pg_stat_statements;
\connect notifications
CREATE EXTENSION IF NOT EXISTS pg_stat_statements;
