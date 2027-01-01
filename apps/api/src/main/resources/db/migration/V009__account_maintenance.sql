ALTER TABLE ledger_accounts ADD COLUMN active BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE accounts
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN archived_at TIMESTAMPTZ;

-- FOR SHARE espera quem estiver encerrando a conta e então lê o valor novo; quem encerrar depois espera este posting.
CREATE FUNCTION reject_closed_account() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    account_active BOOLEAN;
BEGIN
    SELECT active INTO account_active FROM ledger_accounts WHERE id = NEW.ledger_account_id FOR SHARE;
    -- Conta inexistente fica para a chave estrangeira.
    IF NOT account_active THEN
        RAISE EXCEPTION 'Conta contábil % encerrada', NEW.ledger_account_id USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END
$$;

CREATE TRIGGER ledger_postings_open_account BEFORE INSERT ON ledger_postings
    FOR EACH ROW EXECUTE FUNCTION reject_closed_account();
