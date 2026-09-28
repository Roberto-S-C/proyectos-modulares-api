-- project_modules already cascades from projects (V3), but preevaluations and evaluations
-- referencing a project_module had no ON DELETE action, blocking a project delete once any
-- module had been preevaluated or evaluated.

ALTER TABLE project_module_preevaluation
    DROP CONSTRAINT fk_preevaluation_project_module;

ALTER TABLE project_module_preevaluation
    ADD CONSTRAINT fk_preevaluation_project_module
    FOREIGN KEY (project_module_id) REFERENCES project_modules (id)
    ON DELETE CASCADE;

ALTER TABLE project_module_evaluation
    DROP CONSTRAINT fk_project_module_evaluation_project_module;

ALTER TABLE project_module_evaluation
    ADD CONSTRAINT fk_project_module_evaluation_project_module
    FOREIGN KEY (project_module_id) REFERENCES project_modules (id)
    ON DELETE CASCADE;
