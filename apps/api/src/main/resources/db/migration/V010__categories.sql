CREATE TABLE categories (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id),
    parent_id UUID CHECK (parent_id <> id),
    name VARCHAR(100) NOT NULL,
    type VARCHAR(30) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    archived_at TIMESTAMPTZ,
    UNIQUE (user_id, id, type),
    -- Garante que a categoria de cima é do mesmo dono e do mesmo tipo.
    FOREIGN KEY (user_id, parent_id, type) REFERENCES categories (user_id, id, type)
);

-- Só entre as ativas: arquivar libera o nome. NULLS NOT DISTINCT vale para o primeiro nível, que não tem parent_id.
CREATE UNIQUE INDEX categories_active_name ON categories (user_id, type, parent_id, lower(name))
    NULLS NOT DISTINCT WHERE archived_at IS NULL;
