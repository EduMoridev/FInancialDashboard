CREATE TABLE auth_identities (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id),
    provider VARCHAR(30) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    verified_email VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE (provider, subject),
    UNIQUE (user_id, provider)
);
