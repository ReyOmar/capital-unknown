-- FOR UPDATE needs update privilege on one column. Never grant it on profile data.
ALTER TABLE finance.owner ADD COLUMN write_guard BOOLEAN NOT NULL DEFAULT TRUE CHECK (write_guard);
GRANT UPDATE (write_guard) ON finance.owner TO cu_app;

CREATE TABLE finance.account (
    owner_id UUID NOT NULL REFERENCES finance.owner(id),
    id UUID NOT NULL,
    name VARCHAR(150) NOT NULL CHECK (btrim(name) <> ''),
    kind TEXT NOT NULL CHECK (kind IN ('CASH','SAVINGS','CHECKING','WALLET','CREDIT_CARD','OTHER')),
    currency CHAR(3) NOT NULL CHECK (currency = 'COP'),
    signed_opening NUMERIC(19,2) NOT NULL,
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 1 CHECK (version >= 1),
    created_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (owner_id, id),
    CHECK (CASE WHEN kind = 'CREDIT_CARD' THEN signed_opening <= 0 ELSE signed_opening >= 0 END),
    CHECK (signed_opening <> 'NaN'::numeric)
);
CREATE INDEX account_list ON finance.account(owner_id, archived, created_at, id);
REVOKE UPDATE ON finance.account FROM cu_app;
GRANT UPDATE (name, archived, version) ON finance.account TO cu_app;

CREATE TABLE finance.account_receipt (
    owner_id UUID NOT NULL,
    operation TEXT NOT NULL,
    request_key UUID NOT NULL,
    payload TEXT NOT NULL,
    account_id UUID NOT NULL,
    name VARCHAR(150) NOT NULL,
    archived BOOLEAN NOT NULL,
    version BIGINT NOT NULL,
    PRIMARY KEY (owner_id, operation, request_key),
    FOREIGN KEY (owner_id, account_id) REFERENCES finance.account(owner_id, id)
);
REVOKE UPDATE ON finance.account_receipt FROM cu_app;
