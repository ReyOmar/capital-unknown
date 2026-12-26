CREATE TABLE finance.movement (
    owner_id UUID NOT NULL,
    id UUID NOT NULL,
    account_id UUID NOT NULL,
    kind TEXT NOT NULL CHECK (kind IN ('INCOME','EXPENSE')),
    currency CHAR(3) NOT NULL DEFAULT 'COP' CHECK (currency='COP'),
    origin TEXT NOT NULL DEFAULT 'MANUAL',
    created_at TIMESTAMPTZ NOT NULL,
    current_version BIGINT NOT NULL DEFAULT 1 CHECK (current_version > 0),
    PRIMARY KEY (owner_id,id),
    UNIQUE (owner_id,id,kind),
    FOREIGN KEY (owner_id,account_id) REFERENCES finance.account(owner_id,id)
);
CREATE INDEX movement_account ON finance.movement(owner_id,account_id);
REVOKE UPDATE ON finance.movement FROM cu_app;
GRANT UPDATE (current_version) ON finance.movement TO cu_app;

CREATE TABLE finance.movement_revision (
    owner_id UUID NOT NULL,
    movement_id UUID NOT NULL,
    version BIGINT NOT NULL CHECK (version > 0),
    amount NUMERIC(19,2) NOT NULL CHECK (amount > 0 AND amount <> 'NaN'::numeric),
    effective_date DATE NOT NULL,
    description VARCHAR(150) NOT NULL CHECK (btrim(description) <> ''),
    notes VARCHAR(1000),
    status TEXT NOT NULL CHECK (status IN ('POSTED','VOIDED')),
    updated_at TIMESTAMPTZ NOT NULL,
    operation TEXT NOT NULL,
    request_key UUID NOT NULL,
    PRIMARY KEY (owner_id,movement_id,version),
    UNIQUE (owner_id,operation,request_key),
    FOREIGN KEY (owner_id,movement_id) REFERENCES finance.movement(owner_id,id)
);
REVOKE UPDATE ON finance.movement_revision FROM cu_app;
ALTER TABLE finance.movement ADD FOREIGN KEY (owner_id,id,current_version)
    REFERENCES finance.movement_revision(owner_id,movement_id,version) DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE finance.movement_classification
    ADD FOREIGN KEY (owner_id,movement_id,revision)
        REFERENCES finance.movement_revision(owner_id,movement_id,version) DEFERRABLE INITIALLY DEFERRED,
    ADD FOREIGN KEY (owner_id,movement_id,kind)
        REFERENCES finance.movement(owner_id,id,kind) DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE finance.movement_revision ADD FOREIGN KEY (owner_id,movement_id,version)
    REFERENCES finance.movement_classification(owner_id,movement_id,revision) DEFERRABLE INITIALLY DEFERRED;

-- Tags never enter the balance aggregation.
CREATE VIEW finance.account_balance AS
SELECT a.*, a.signed_opening + COALESCE((
    SELECT SUM(CASE m.kind WHEN 'INCOME' THEN r.amount ELSE -r.amount END)
    FROM finance.movement m JOIN finance.movement_revision r
      ON r.owner_id=m.owner_id AND r.movement_id=m.id AND r.version=m.current_version
    WHERE m.owner_id=a.owner_id AND m.account_id=a.id AND r.status='POSTED'
),0) AS balance FROM finance.account a;
REVOKE INSERT, UPDATE ON finance.account_balance FROM cu_app;

-- Before V5 all account receipts had balance equal to the opening.
ALTER TABLE finance.account_receipt ADD COLUMN balance NUMERIC(19,2);
UPDATE finance.account_receipt r SET balance=a.signed_opening
FROM finance.account a WHERE r.owner_id=a.owner_id AND r.account_id=a.id;
ALTER TABLE finance.account_receipt ALTER COLUMN balance SET NOT NULL;

CREATE VIEW finance.movement_detail AS
SELECT m.owner_id,m.id,m.account_id,m.kind,m.created_at,m.current_version,
       r.version,r.amount,r.effective_date,r.description,r.notes,r.status,r.updated_at,r.operation,r.request_key,
       c.category_id,ARRAY(SELECT t.tag_id FROM finance.movement_tag t
           WHERE t.owner_id=m.owner_id AND t.movement_id=m.id AND t.revision=r.version ORDER BY t.tag_id) AS tag_ids
FROM finance.movement m JOIN finance.movement_revision r ON r.owner_id=m.owner_id AND r.movement_id=m.id
JOIN finance.movement_classification c ON c.owner_id=m.owner_id AND c.movement_id=m.id AND c.revision=r.version;
REVOKE INSERT, UPDATE ON finance.movement_detail FROM cu_app;
