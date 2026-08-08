CREATE TABLE accounts (
    id              TEXT PRIMARY KEY,
    name            TEXT,
    lastname        TEXT,
    email           TEXT,
    profile_picture TEXT,
    role            TEXT
);

CREATE TABLE modules (
    id   INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name TEXT
);

CREATE TABLE projects (
    id                INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name              TEXT,
    description       TEXT,
    status            TEXT,
    presentation_date TEXT,
    advisor_id        TEXT,

    CONSTRAINT fk_projects_advisor
        FOREIGN KEY (advisor_id) REFERENCES accounts (id)
);

CREATE TABLE project_evaluators (
    id           INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    evaluator_id TEXT,
    project_id   INTEGER,

    CONSTRAINT fk_project_evaluators_evaluator
        FOREIGN KEY (evaluator_id) REFERENCES accounts (id),
    CONSTRAINT fk_project_evaluators_project
        FOREIGN KEY (project_id) REFERENCES projects (id)
);

CREATE TABLE project_members (
    id         INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id  TEXT UNIQUE,
    project_id INTEGER,

    CONSTRAINT fk_project_members_member
        FOREIGN KEY (member_id) REFERENCES accounts (id),
    CONSTRAINT fk_project_members_project
        FOREIGN KEY (project_id) REFERENCES projects (id)
);

CREATE TABLE file_types (
    id     INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name   TEXT,
    format TEXT
);

CREATE TABLE project_files (
    id           INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    url          TEXT,
    status       TEXT,
    file_type_id INTEGER,
    project_id   INTEGER,

    CONSTRAINT fk_project_files_file_type
        FOREIGN KEY (file_type_id) REFERENCES file_types (id),
    CONSTRAINT fk_project_files_project
        FOREIGN KEY (project_id) REFERENCES projects (id)
);

CREATE TABLE module_questions (
    id        INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    question  TEXT,
    module_id INTEGER,

    CONSTRAINT fk_module_questions_module
        FOREIGN KEY (module_id) REFERENCES modules (id)
);

CREATE TABLE project_modules (
    id         INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    status     TEXT,
    project_id INTEGER,
    module_id  INTEGER,

    CONSTRAINT fk_project_modules_project
        FOREIGN KEY (project_id) REFERENCES projects (id),
    CONSTRAINT fk_project_modules_module
        FOREIGN KEY (module_id) REFERENCES modules (id)
);

CREATE TABLE project_module_preevaluation (
    id                INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    progress          TEXT,
    evaluator_id      TEXT,
    project_module_id INTEGER,

    CONSTRAINT fk_preevaluation_evaluator
        FOREIGN KEY (evaluator_id) REFERENCES accounts (id),
    CONSTRAINT fk_preevaluation_project_module
        FOREIGN KEY (project_module_id) REFERENCES project_modules (id)
);
