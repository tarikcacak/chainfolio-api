CREATE TABLE wallet (
    id         UUID PRIMARY KEY,
    address    VARCHAR(42) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_wallet_address UNIQUE (address)
);

CREATE TABLE portfolio_snapshot (
    id          UUID PRIMARY KEY,
    wallet_id   UUID NOT NULL REFERENCES wallet (id) ON DELETE CASCADE,
    eth_balance NUMERIC(38, 18) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_portfolio_snapshot_wallet_id ON portfolio_snapshot (wallet_id);

CREATE TABLE token_balance (
    id                UUID PRIMARY KEY,
    snapshot_id       UUID NOT NULL REFERENCES portfolio_snapshot (id) ON DELETE CASCADE,
    symbol            VARCHAR(20) NOT NULL,
    contract_address  VARCHAR(42) NOT NULL,
    balance           NUMERIC(38, 18) NOT NULL
);

CREATE INDEX idx_token_balance_snapshot_id ON token_balance (snapshot_id);
