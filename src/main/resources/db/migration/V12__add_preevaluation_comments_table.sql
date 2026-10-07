CREATE TABLE preevaluation_comments (
    id                       INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    comment                  VARCHAR(500) NOT NULL,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    account_id               TEXT,
    project_id               INTEGER,
    presentation_semester_id INTEGER,

    CONSTRAINT fk_preevaluation_comments_account
        FOREIGN KEY (account_id) REFERENCES accounts (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_preevaluation_comments_project
        FOREIGN KEY (project_id) REFERENCES projects (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_preevaluation_comments_presentation_semester
        FOREIGN KEY (presentation_semester_id) REFERENCES presentation_semesters (id)
);
