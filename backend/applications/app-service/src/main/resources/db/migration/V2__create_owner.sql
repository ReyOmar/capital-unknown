CREATE TABLE finance.owner (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE CHECK (email = lower(btrim(email))),
    display_name VARCHAR(150) NOT NULL CHECK (btrim(display_name) <> ''),
    password_hash TEXT NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'COP' CHECK (currency = 'COP'),
    time_zone TEXT NOT NULL DEFAULT 'America/Bogota'
);
REVOKE INSERT, UPDATE ON finance.owner FROM cu_app;
