-- Keep only a fingerprint of the confirmed request. Never persist a preview or the source file.
CREATE TABLE finance.csv_receipt (
    owner_id UUID NOT NULL REFERENCES finance.owner(id),
    request_key UUID NOT NULL,
    fingerprint CHAR(64) NOT NULL,
    imported INTEGER NOT NULL CHECK (imported BETWEEN 1 AND 100),
    PRIMARY KEY (owner_id,request_key)
);
REVOKE UPDATE ON finance.csv_receipt FROM cu_app;
