CREATE TABLE ledger_accounts (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id),
    code VARCHAR(80) NOT NULL,
    name VARCHAR(150) NOT NULL,
    type VARCHAR(30) NOT NULL CHECK (type IN ('ASSET', 'LIABILITY', 'EQUITY', 'INCOME', 'EXPENSE')),
    currency_code CHAR(3) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, code),
    -- Alvo da chave estrangeira dos postings, que assim garante o dono e a moeda.
    UNIQUE (user_id, id, currency_code)
);

CREATE TABLE journal_entries (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id),
    business_date DATE NOT NULL,
    source_type VARCHAR(40) NOT NULL,
    source_id UUID NOT NULL,
    reversal_of UUID UNIQUE,
    memo TEXT,
    posted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, id),
    FOREIGN KEY (user_id, reversal_of) REFERENCES journal_entries (user_id, id)
);

CREATE TABLE ledger_postings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    journal_entry_id UUID NOT NULL,
    ledger_account_id UUID NOT NULL,
    side VARCHAR(6) NOT NULL CHECK (side IN ('DEBIT', 'CREDIT')),
    amount NUMERIC(24, 8) NOT NULL CHECK (amount > 0),
    currency_code CHAR(3) NOT NULL,
    amount_brl NUMERIC(24, 8) NOT NULL CHECK (amount_brl > 0),
    CHECK (currency_code <> 'BRL' OR amount = amount_brl),
    FOREIGN KEY (user_id, journal_entry_id) REFERENCES journal_entries (user_id, id),
    FOREIGN KEY (user_id, ledger_account_id, currency_code) REFERENCES ledger_accounts (user_id, id, currency_code)
);

CREATE INDEX ledger_postings_entry ON ledger_postings (journal_entry_id);
CREATE INDEX ledger_postings_account ON ledger_postings (ledger_account_id);

CREATE FUNCTION reject_ledger_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Ledger imutável: % em %', TG_OP, TG_TABLE_NAME USING ERRCODE = 'check_violation';
END
$$;

CREATE TRIGGER journal_entries_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON journal_entries
    FOR EACH STATEMENT EXECUTE FUNCTION reject_ledger_change();

CREATE TRIGGER ledger_postings_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON ledger_postings
    FOR EACH STATEMENT EXECUTE FUNCTION reject_ledger_change();

-- now() é o início da transação: só a que criou o lançamento pode incluir postings nele.
CREATE FUNCTION reject_late_posting() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (SELECT FROM journal_entries WHERE id = NEW.journal_entry_id AND posted_at = now()) THEN
        RAISE EXCEPTION 'Lançamento % inexistente ou encerrado', NEW.journal_entry_id USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END
$$;

CREATE TRIGGER ledger_postings_open_entry BEFORE INSERT ON ledger_postings
    FOR EACH ROW EXECUTE FUNCTION reject_late_posting();

-- Conferido no commit, com todos os postings gravados. Sem postings a soma é nula, o que também é recusado.
CREATE FUNCTION check_journal_balance() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF (SELECT sum(CASE side WHEN 'DEBIT' THEN amount_brl ELSE -amount_brl END)
        FROM ledger_postings WHERE journal_entry_id = NEW.id) IS DISTINCT FROM 0 THEN
        RAISE EXCEPTION 'Lançamento % vazio ou desequilibrado', NEW.id USING ERRCODE = 'check_violation';
    END IF;
    RETURN NULL;
END
$$;

CREATE CONSTRAINT TRIGGER journal_entries_balanced AFTER INSERT ON journal_entries
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION check_journal_balance();
