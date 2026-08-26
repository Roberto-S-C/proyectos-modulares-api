ALTER TABLE project_files
    ADD COLUMN uploaded_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

CREATE TABLE file_reviews (
    id   INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    review TEXT,
    status TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    file_id INTEGER,
    account_id TEXT,

    CONSTRAINT  fk_file_reviews_file
        FOREIGN KEY (file_id) REFERENCES project_files (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_file_reviews_account
        FOREIGN KEY (account_id) REFERENCES accounts (id)
        ON DELETE CASCADE
);