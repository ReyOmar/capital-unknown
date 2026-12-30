CREATE TABLE finance.recurring (
    owner_id UUID NOT NULL,
    id UUID NOT NULL,
    request_key UUID NOT NULL,
    account_id UUID NOT NULL,
    kind TEXT NOT NULL CHECK (kind IN ('EXPENSE','INCOME')),
    category_id UUID NOT NULL,
    category_version BIGINT NOT NULL,
    amount NUMERIC(19,2) NOT NULL CHECK (amount > 0 AND amount <> 'NaN'::numeric),
    description VARCHAR(150) NOT NULL CHECK (btrim(description) <> ''),
    first_date DATE NOT NULL,
    frequency TEXT NOT NULL CHECK (frequency IN ('WEEKLY','EVERY_15_DAYS','MONTHLY','YEARLY')),
    PRIMARY KEY (owner_id,id),
    UNIQUE (owner_id,request_key),
    FOREIGN KEY (owner_id,account_id) REFERENCES finance.account(owner_id,id),
    FOREIGN KEY (owner_id,category_id,category_version,kind)
        REFERENCES finance.catalog_revision(owner_id,id,version,kind)
);

CREATE TABLE finance.recurring_status (
    owner_id UUID NOT NULL,
    series_id UUID NOT NULL,
    request_key UUID NOT NULL,
    version BIGINT NOT NULL CHECK (version > 1),
    paused BOOLEAN NOT NULL,
    PRIMARY KEY (owner_id,series_id,version),
    UNIQUE (owner_id,request_key),
    FOREIGN KEY (owner_id,series_id) REFERENCES finance.recurring(owner_id,id)
);

CREATE TABLE finance.occurrence (
    owner_id UUID NOT NULL,
    series_id UUID NOT NULL,
    due_date DATE NOT NULL,
    movement_id UUID NOT NULL,
    request_key UUID NOT NULL,
    PRIMARY KEY (owner_id,series_id,due_date),
    UNIQUE (owner_id,request_key),
    UNIQUE (owner_id,movement_id),
    FOREIGN KEY (owner_id,series_id) REFERENCES finance.recurring(owner_id,id),
    FOREIGN KEY (owner_id,movement_id) REFERENCES finance.movement(owner_id,id)
);

REVOKE UPDATE ON finance.recurring, finance.recurring_status, finance.occurrence FROM cu_app;
