-- Alvo da chave estrangeira dos pagamentos, que assim são sempre do dono da transação.
ALTER TABLE transactions ADD UNIQUE (user_id, id);

-- Cada pagamento vale um lançamento. Corrigir estorna esse lançamento e aponta para o novo.
CREATE TABLE payments (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    transaction_id UUID NOT NULL,
    account_id UUID NOT NULL,
    journal_entry_id UUID NOT NULL UNIQUE,
    amount NUMERIC(24, 8) NOT NULL CHECK (amount > 0),
    currency_code CHAR(3) NOT NULL,
    payment_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    reversed_at TIMESTAMPTZ,
    FOREIGN KEY (user_id, transaction_id) REFERENCES transactions (user_id, id),
    FOREIGN KEY (user_id, account_id) REFERENCES accounts (user_id, id),
    FOREIGN KEY (user_id, journal_entry_id) REFERENCES journal_entries (user_id, id)
);

CREATE INDEX payments_transaction ON payments (transaction_id);
