CREATE TABLE user_settings (
    user_id UUID PRIMARY KEY REFERENCES users (id),
    idle_minutes INT NOT NULL CHECK (idle_minutes BETWEEN 5 AND 240),
    updated_at TIMESTAMPTZ NOT NULL
);
