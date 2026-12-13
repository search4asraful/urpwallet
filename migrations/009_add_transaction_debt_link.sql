ALTER TABLE transactions ADD COLUMN debt_id TEXT;
ALTER TABLE transactions ADD COLUMN debt_role TEXT;
CREATE INDEX IF NOT EXISTS idx_transactions_debt ON transactions(debt_id);
