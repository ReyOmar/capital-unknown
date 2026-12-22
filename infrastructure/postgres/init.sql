\set ON_ERROR_STOP on
\getenv migration_password MIGRATION_PASSWORD
\getenv app_password APP_PASSWORD

BEGIN;
CREATE ROLE cu_migrator LOGIN PASSWORD :'migration_password';
CREATE ROLE cu_app LOGIN PASSWORD :'app_password';
REVOKE ALL ON DATABASE capital_unknown FROM PUBLIC;
GRANT CONNECT ON DATABASE capital_unknown TO cu_migrator, cu_app;
REVOKE ALL ON SCHEMA public FROM PUBLIC;
CREATE SCHEMA migrations AUTHORIZATION cu_migrator;
CREATE SCHEMA finance AUTHORIZATION cu_migrator;
ALTER ROLE cu_app IN DATABASE capital_unknown SET search_path = finance;
COMMIT;
