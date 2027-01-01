-- Alvo da chave estrangeira da conta sugerida, que assim é sempre do mesmo dono.
ALTER TABLE accounts ADD UNIQUE (user_id, id);

-- O estado não fica aqui: depende dos pagamentos e da data de hoje.
CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id),
    type VARCHAR(30) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    title VARCHAR(150) NOT NULL,
    amount NUMERIC(24, 8) NOT NULL CHECK (amount > 0),
    currency_code CHAR(3) NOT NULL,
    transaction_date DATE NOT NULL,
    due_date DATE,
    category_id UUID,
    default_account_id UUID,
    counterparty VARCHAR(150),
    payment_method VARCHAR(30)
        CHECK (payment_method IN ('PIX', 'CASH', 'DEBIT_CARD', 'BOLETO', 'BANK_TRANSFER', 'OTHER')),
    description TEXT,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    cancelled_at TIMESTAMPTZ,
    -- Garante que a categoria é do mesmo dono e do mesmo tipo.
    FOREIGN KEY (user_id, category_id, type) REFERENCES categories (user_id, id, type),
    FOREIGN KEY (user_id, default_account_id) REFERENCES accounts (user_id, id)
);

CREATE INDEX transactions_newest ON transactions (user_id, transaction_date DESC, created_at DESC, id);
