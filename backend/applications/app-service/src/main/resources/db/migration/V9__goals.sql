CREATE TABLE finance.goal (
    owner_id UUID NOT NULL REFERENCES finance.owner(id),
    id UUID NOT NULL,
    request_key UUID NOT NULL,
    name VARCHAR(100) NOT NULL CHECK (btrim(name)<>''),
    description VARCHAR(500) NOT NULL,
    target NUMERIC(19,2) NOT NULL CHECK (target>0 AND target<>'NaN'::numeric),
    due_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (owner_id,id),
    UNIQUE (owner_id,request_key)
);
CREATE TABLE finance.goal_entry (
    owner_id UUID NOT NULL,
    goal_id UUID NOT NULL,
    request_key UUID NOT NULL,
    delta NUMERIC(19,2) NOT NULL CHECK (delta<>0 AND delta<>'NaN'::numeric),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (owner_id,goal_id,request_key),
    FOREIGN KEY (owner_id,goal_id) REFERENCES finance.goal(owner_id,id)
);
REVOKE UPDATE ON finance.goal, finance.goal_entry FROM cu_app;
CREATE VIEW finance.goal_balance AS
SELECT g.*,COALESCE(sum(e.delta),0) AS reserved
FROM finance.goal g LEFT JOIN finance.goal_entry e
  ON e.owner_id=g.owner_id AND e.goal_id=g.id
GROUP BY g.owner_id,g.id;
REVOKE INSERT, UPDATE ON finance.goal_balance FROM cu_app;
