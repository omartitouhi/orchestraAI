-- A workflow is the JSON document of schemas/workflow.schema.json, stored as is (ADR-001).
CREATE TABLE workflows (
    id          UUID PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    definition  JSONB        NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL
);
