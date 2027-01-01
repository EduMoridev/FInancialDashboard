-- Um pagamento com data até esta pode já estar no saldo que o ajuste deixou igual ao do banco.
ALTER TABLE accounts ADD COLUMN last_adjustment_date DATE;

UPDATE accounts SET last_adjustment_date = (
    SELECT max(business_date) FROM journal_entries
    WHERE source_type = 'ACCOUNT_ADJUSTMENT' AND user_id = accounts.user_id AND source_id = accounts.id);
