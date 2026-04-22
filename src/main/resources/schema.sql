CREATE TABLE IF NOT EXISTS account (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id  UUID NOT NULL,
    country      VARCHAR(64) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_account_customer ON account(customer_id);

CREATE TABLE IF NOT EXISTS balance (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id   UUID NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    currency     VARCHAR(3) NOT NULL,
    available    NUMERIC(19,2) NOT NULL DEFAULT 0,
    UNIQUE (account_id, currency)
);

CREATE INDEX IF NOT EXISTS idx_balance_account ON balance(account_id);

CREATE TABLE IF NOT EXISTS transaction (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id    UUID NOT NULL REFERENCES account(id),
    currency      VARCHAR(3) NOT NULL,
    amount        NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    direction     VARCHAR(3) NOT NULL CHECK (direction IN ('IN','OUT')),
    description   TEXT NOT NULL,
    balance_after NUMERIC(19,2) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_tx_account ON transaction(account_id);
CREATE INDEX IF NOT EXISTS idx_tx_created ON transaction(created_at);
