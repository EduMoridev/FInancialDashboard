-- SET CONSTRAINTS IMMEDIATE antecipa a conferência do lançamento (V005), e um posting incluído depois dela entrava sem
-- conferência. Agora cada posting também é conferido no commit; o trigger do lançamento continua para os vazios.
CREATE OR REPLACE FUNCTION check_journal_balance() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    entry UUID;
BEGIN
    IF TG_TABLE_NAME = 'journal_entries' THEN
        entry := NEW.id;
    ELSE
        entry := NEW.journal_entry_id;
    END IF;
    IF (SELECT sum(CASE side WHEN 'DEBIT' THEN amount_brl ELSE -amount_brl END)
        FROM ledger_postings WHERE journal_entry_id = entry) IS DISTINCT FROM 0 THEN
        RAISE EXCEPTION 'Lançamento % vazio ou desequilibrado', entry USING ERRCODE = 'check_violation';
    END IF;
    RETURN NULL;
END
$$;

CREATE CONSTRAINT TRIGGER ledger_postings_balanced AFTER INSERT ON ledger_postings
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION check_journal_balance();
