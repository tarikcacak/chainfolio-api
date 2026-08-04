ALTER TABLE portfolio_snapshot
    ADD COLUMN total_usd NUMERIC(20, 6);

ALTER TABLE token_balance
    RENAME COLUMN contract_address TO contract;

ALTER TABLE token_balance
    ADD COLUMN price_usd NUMERIC(20, 6),
    ADD COLUMN value_usd NUMERIC(20, 6);
