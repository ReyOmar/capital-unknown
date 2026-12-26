-- The immutable revision doubles as the receipt for a successful request.
CREATE TABLE finance.catalog_revision (
    owner_id UUID NOT NULL REFERENCES finance.owner(id),
    id UUID NOT NULL,
    kind TEXT NOT NULL CHECK (kind IN ('INCOME','EXPENSE','TAG')),
    name VARCHAR(150) NOT NULL CHECK (btrim(name) <> ''),
    color TEXT NOT NULL CHECK (color ~ '^#[0-9A-F]{6}$'),
    icon VARCHAR(150) NOT NULL CHECK (btrim(icon) <> ''),
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 1 CHECK (version > 0),
    operation TEXT,
    request_key UUID,
    CHECK ((operation IS NULL) = (request_key IS NULL)),
    PRIMARY KEY (owner_id, id, version),
    UNIQUE (owner_id, operation, request_key),
    UNIQUE (owner_id, id, version, kind)
);
REVOKE UPDATE ON finance.catalog_revision FROM cu_app;

CREATE VIEW finance.catalog_current AS
SELECT DISTINCT ON (owner_id, id) *
FROM finance.catalog_revision ORDER BY owner_id, id, version DESC;
REVOKE INSERT, UPDATE ON finance.catalog_current FROM cu_app;

CREATE FUNCTION finance.seed_categories(person UUID) RETURNS void LANGUAGE sql AS $$
    INSERT INTO finance.catalog_revision (owner_id, id, kind, name, color, icon)
    SELECT person, gen_random_uuid(), kind, name, color, icon FROM (VALUES
        ('EXPENSE','Alimentación','#047857','🍎'),
        ('EXPENSE','Vivienda','#4338CA','🏠'),
        ('EXPENSE','Transporte','#0369A1','🚌'),
        ('EXPENSE','Salud','#BE123C','🩺'),
        ('EXPENSE','Educación','#4338CA','📚'),
        ('EXPENSE','Entretenimiento','#7E22CE','🎬'),
        ('EXPENSE','Servicios','#B45309','💡'),
        ('EXPENSE','Suscripciones','#0369A1','📱'),
        ('EXPENSE','Compras','#BE123C','🛍️'),
        ('EXPENSE','Mascotas','#B45309','🐾'),
        ('EXPENSE','Deudas','#BE123C','💳'),
        ('EXPENSE','Otros','#475569','📦'),
        ('INCOME','Salario','#047857','💼'),
        ('INCOME','Trabajo independiente','#0369A1','💻'),
        ('INCOME','Rendimientos','#047857','📈'),
        ('INCOME','Regalos','#7E22CE','🎁'),
        ('INCOME','Reembolsos','#0369A1','↩️'),
        ('INCOME','Otros','#475569','📦')
    ) AS defaults(kind, name, color, icon);
$$;
CREATE FUNCTION finance.initialize_catalog() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    PERFORM finance.seed_categories(NEW.id);
    RETURN NEW;
END;
$$;
REVOKE EXECUTE ON FUNCTION finance.seed_categories(UUID), finance.initialize_catalog() FROM PUBLIC;
CREATE TRIGGER owner_catalog AFTER INSERT ON finance.owner
    FOR EACH ROW EXECUTE FUNCTION finance.initialize_catalog();
SELECT finance.seed_categories(id) FROM finance.owner;

-- One classification per movement revision. Amounts belong only to movements.
CREATE TABLE finance.movement_classification (
    owner_id UUID NOT NULL,
    movement_id UUID NOT NULL,
    revision BIGINT NOT NULL CHECK (revision > 0),
    kind TEXT NOT NULL CHECK (kind IN ('INCOME','EXPENSE')),
    category_id UUID NOT NULL,
    category_version BIGINT NOT NULL,
    PRIMARY KEY (owner_id, movement_id, revision),
    FOREIGN KEY (owner_id, category_id, category_version, kind)
        REFERENCES finance.catalog_revision(owner_id, id, version, kind)
);
CREATE TABLE finance.movement_tag (
    owner_id UUID NOT NULL,
    movement_id UUID NOT NULL,
    revision BIGINT NOT NULL,
    tag_id UUID NOT NULL,
    tag_version BIGINT NOT NULL,
    kind TEXT NOT NULL DEFAULT 'TAG' CHECK (kind='TAG'),
    PRIMARY KEY (owner_id, movement_id, revision, tag_id),
    FOREIGN KEY (owner_id, movement_id, revision)
        REFERENCES finance.movement_classification(owner_id, movement_id, revision),
    FOREIGN KEY (owner_id, tag_id, tag_version, kind)
        REFERENCES finance.catalog_revision(owner_id, id, version, kind)
);
REVOKE UPDATE ON finance.movement_classification, finance.movement_tag FROM cu_app;
