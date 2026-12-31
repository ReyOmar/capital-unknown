CREATE TABLE finance.preferences (
    owner_id UUID NOT NULL REFERENCES finance.owner(id),
    version BIGINT NOT NULL CHECK (version > 1),
    request_key UUID NOT NULL,
    theme TEXT NOT NULL CHECK (theme IN ('SYSTEM','LIGHT','DARK')),
    text_size TEXT NOT NULL CHECK (text_size IN ('NORMAL','LARGE','EXTRA_LARGE')),
    contrast BOOLEAN NOT NULL,
    reduced_motion BOOLEAN NOT NULL,
    privacy BOOLEAN NOT NULL,
    PRIMARY KEY (owner_id,version),
    UNIQUE (owner_id,request_key)
);
REVOKE UPDATE ON finance.preferences FROM cu_app;
