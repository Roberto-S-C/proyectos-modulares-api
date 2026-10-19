-- Expo push tokens: one per app install on a device. An account can have several (one per
-- device), but a token belongs to a single account at a time, whoever signed in last on it.
CREATE TABLE push_tokens (
    id         INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    token      VARCHAR(255) NOT NULL,
    account_id TEXT NOT NULL,
    -- Last time the device registered the token, to spot stale ones
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_push_tokens_token UNIQUE (token),
    CONSTRAINT fk_push_tokens_account
        FOREIGN KEY (account_id) REFERENCES accounts (id)
        ON DELETE CASCADE
);

-- An account's tokens, looked up when sending it a notification
CREATE INDEX idx_push_tokens_account ON push_tokens (account_id);
