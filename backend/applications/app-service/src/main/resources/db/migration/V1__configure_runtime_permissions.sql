-- Flyway owns its history in migrations. The application only accesses finance.
GRANT USAGE ON SCHEMA finance TO cu_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA finance
    GRANT SELECT, INSERT, UPDATE ON TABLES TO cu_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA finance
    GRANT USAGE ON SEQUENCES TO cu_app;
