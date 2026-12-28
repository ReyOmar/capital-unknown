-- A revision is also the immutable receipt for one write.
CREATE TABLE finance.budget_revision (
    owner_id UUID NOT NULL,
    month_start DATE NOT NULL CHECK (EXTRACT(DAY FROM month_start) = 1),
    target_id UUID NOT NULL,
    target_version BIGINT NOT NULL,
    kind TEXT NOT NULL CHECK (kind IN ('EXPENSE','TAG')),
    limit_amount NUMERIC(19,2) NOT NULL CHECK (limit_amount > 0 AND limit_amount <> 'NaN'::numeric),
    version BIGINT NOT NULL CHECK (version > 0),
    request_key UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (owner_id,month_start,target_id,version),
    UNIQUE (owner_id,request_key),
    FOREIGN KEY (owner_id,target_id,target_version,kind)
        REFERENCES finance.catalog_revision(owner_id,id,version,kind)
);
REVOKE UPDATE ON finance.budget_revision FROM cu_app;
