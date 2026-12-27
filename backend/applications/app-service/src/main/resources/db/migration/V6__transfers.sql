-- A transfer is one revision with two opposite effects, never two independent writes.
ALTER TABLE finance.movement
    DROP CONSTRAINT movement_kind_check,
    ADD COLUMN destination_id UUID,
    ADD CHECK (kind IN ('INCOME','EXPENSE','TRANSFER')),
    ADD CHECK ((kind='TRANSFER') = (destination_id IS NOT NULL)),
    ADD CHECK (destination_id <> account_id),
    ADD FOREIGN KEY (owner_id,destination_id) REFERENCES finance.account(owner_id,id);
CREATE INDEX movement_destination ON finance.movement(owner_id,destination_id) WHERE destination_id IS NOT NULL;

-- Keep the mandatory classification for ordinary revisions, including existing rows.
ALTER TABLE finance.movement_revision ADD COLUMN kind TEXT;
UPDATE finance.movement_revision r SET kind=m.kind FROM finance.movement m
WHERE m.owner_id=r.owner_id AND m.id=r.movement_id;
ALTER TABLE finance.movement_revision
    ALTER COLUMN kind SET NOT NULL,
    ADD FOREIGN KEY (owner_id,movement_id,kind) REFERENCES finance.movement(owner_id,id,kind),
    ADD COLUMN classified_id UUID GENERATED ALWAYS AS
        (CASE WHEN kind <> 'TRANSFER' THEN movement_id END) STORED,
    DROP CONSTRAINT movement_revision_owner_id_movement_id_version_fkey,
    ADD FOREIGN KEY (owner_id,classified_id,version)
        REFERENCES finance.movement_classification(owner_id,movement_id,revision) DEFERRABLE INITIALLY DEFERRED;

CREATE OR REPLACE VIEW finance.account_balance AS
SELECT a.*, a.signed_opening + COALESCE((
    SELECT SUM(CASE WHEN m.kind='INCOME' OR m.destination_id=a.id THEN r.amount ELSE -r.amount END)
    FROM finance.movement m JOIN finance.movement_revision r
      ON r.owner_id=m.owner_id AND r.movement_id=m.id AND r.version=m.current_version
    WHERE m.owner_id=a.owner_id AND (m.account_id=a.id OR m.destination_id=a.id) AND r.status='POSTED'
),0) AS balance FROM finance.account a;

CREATE OR REPLACE VIEW finance.movement_detail AS
SELECT m.owner_id,m.id,m.account_id,m.kind,m.created_at,m.current_version,
       r.version,r.amount,r.effective_date,r.description,r.notes,r.status,r.updated_at,r.operation,r.request_key,
       c.category_id,ARRAY(SELECT t.tag_id FROM finance.movement_tag t
           WHERE t.owner_id=m.owner_id AND t.movement_id=m.id AND t.revision=r.version ORDER BY t.tag_id) AS tag_ids,
       m.destination_id
FROM finance.movement m JOIN finance.movement_revision r ON r.owner_id=m.owner_id AND r.movement_id=m.id
LEFT JOIN finance.movement_classification c ON c.owner_id=m.owner_id AND c.movement_id=m.id AND c.revision=r.version;
