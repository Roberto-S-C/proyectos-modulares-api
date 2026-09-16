CREATE TABLE project_module_evaluation(
    id                INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    score             INTEGER NOT NULL CHECK (score BETWEEN 1 AND 5),
    evaluator_id      TEXT,
    project_module_id INTEGER,
    module_question_id INTEGER,

    CONSTRAINT fk_project_module_evaluation_evaluator
        FOREIGN KEY (evaluator_id) REFERENCES accounts (id),
    CONSTRAINT fk_project_module_evaluation_project_module
        FOREIGN KEY (project_module_id) REFERENCES project_modules (id),
    CONSTRAINT fk_project_module_evaluation_module_question
        FOREIGN KEY (module_question_id) REFERENCES module_questions (id),
    CONSTRAINT uq_project_module_evaluation_entry
        UNIQUE (evaluator_id, project_module_id, module_question_id)
);

ALTER TABLE project_modules ADD COLUMN score DECIMAL(5, 2);

ALTER TABLE projects ADD COLUMN score DECIMAL(5, 2);