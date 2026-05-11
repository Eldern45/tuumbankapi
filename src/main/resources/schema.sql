CREATE SCHEMA IF NOT EXISTS tuum;
SET search_path TO tuum;

CREATE TABLE IF NOT EXISTS tuum.account (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id  UUID NOT NULL,
    country      VARCHAR(64) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_account_customer ON tuum.account(customer_id);

CREATE TABLE IF NOT EXISTS tuum.balance (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id   UUID NOT NULL REFERENCES tuum.account(id) ON DELETE CASCADE,
    currency     VARCHAR(3) NOT NULL,
    available    NUMERIC(19,2) NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (account_id, currency)
);

CREATE INDEX IF NOT EXISTS idx_balance_account ON tuum.balance(account_id);

CREATE TABLE IF NOT EXISTS tuum.transaction (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id    UUID NOT NULL REFERENCES tuum.account(id),
    currency      VARCHAR(3) NOT NULL,
    amount        NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    direction     VARCHAR(3) NOT NULL CHECK (direction IN ('IN','OUT')),
    description   TEXT NOT NULL,
    balance_after NUMERIC(19,2) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_tx_account ON tuum.transaction(account_id);
CREATE INDEX IF NOT EXISTS idx_tx_created ON tuum.transaction(created_at);

CREATE TABLE IF NOT EXISTS tuum.outbox (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    routing_key  VARCHAR(255) NOT NULL,
    payload      JSONB NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    sent_at      TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_outbox_unsent ON tuum.outbox(created_at) WHERE sent_at IS NULL;
