ALTER TABLE purchase_request
    ADD COLUMN version   BIGINT      NOT NULL DEFAULT 0,
    ADD COLUMN po_number VARCHAR(50) UNIQUE;

ALTER TABLE approval
    ADD COLUMN stage      VARCHAR(30) NOT NULL DEFAULT 'MANAGER',
    ADD COLUMN decided_at TIMESTAMPTZ,
    ALTER COLUMN approver_id DROP NOT NULL;

ALTER TABLE approval
    ADD CONSTRAINT uq_approval_request_stage UNIQUE (purchase_request_id, stage);
