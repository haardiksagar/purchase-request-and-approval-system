CREATE TABLE app_user (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    role          VARCHAR(30)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE product (
    id             BIGSERIAL PRIMARY KEY,
    sku            VARCHAR(50)    NOT NULL UNIQUE,
    name           VARCHAR(150)   NOT NULL,
    category       VARCHAR(100)   NOT NULL,
    unit_price_inr NUMERIC(12, 2) NOT NULL CHECK (unit_price_inr > 0)
);

CREATE TABLE purchase_request (
    id            BIGSERIAL PRIMARY KEY,
    requester_id  BIGINT         NOT NULL REFERENCES app_user(id),
    justification TEXT           NOT NULL CHECK (length(justification) >= 20),
    status        VARCHAR(30)    NOT NULL DEFAULT 'PENDING',
    total_amount  NUMERIC(14, 2) NOT NULL CHECK (total_amount > 0),
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE TABLE request_item (
    id                  BIGSERIAL PRIMARY KEY,
    purchase_request_id BIGINT         NOT NULL REFERENCES purchase_request(id) ON DELETE CASCADE,
    product_id          BIGINT         NOT NULL REFERENCES product(id),
    quantity            INTEGER        NOT NULL CHECK (quantity > 0),
    unit_price          NUMERIC(12, 2) NOT NULL CHECK (unit_price > 0)
);

CREATE TABLE approval (
    id                  BIGSERIAL PRIMARY KEY,
    purchase_request_id BIGINT      NOT NULL REFERENCES purchase_request(id) ON DELETE CASCADE,
    approver_id         BIGINT      NOT NULL REFERENCES app_user(id),
    decision            VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    comment             TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Partial index: only indexes rows that are still waiting for approval
CREATE INDEX idx_pending_approvals
    ON approval (approver_id)
    WHERE decision = 'PENDING';
