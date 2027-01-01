-- O saldo não fica aqui: é a soma dos postings da conta contábil.
CREATE TABLE accounts (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id),
    ledger_account_id UUID NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(30) NOT NULL CHECK (type IN ('CHECKING', 'SAVINGS', 'INVESTMENT')),
    currency_code CHAR(3) NOT NULL,
    opening_balance NUMERIC(24, 8) NOT NULL,
    opening_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Garante que a conta contábil é do mesmo dono e da mesma moeda.
    FOREIGN KEY (user_id, ledger_account_id, currency_code) REFERENCES ledger_accounts (user_id, id, currency_code)
);

CREATE INDEX accounts_user ON accounts (user_id);
