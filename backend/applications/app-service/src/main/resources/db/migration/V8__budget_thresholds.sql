ALTER TABLE finance.budget_revision
    ADD COLUMN threshold INTEGER NOT NULL DEFAULT 80 CHECK (threshold BETWEEN 1 AND 100);
