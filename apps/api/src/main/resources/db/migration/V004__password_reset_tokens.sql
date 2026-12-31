CREATE TABLE password_reset_tokens (
    user_id UUID PRIMARY KEY REFERENCES users (id),
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL
);
