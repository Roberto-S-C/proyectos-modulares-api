ALTER TABLE project_evaluators
    DROP CONSTRAINT fk_project_evaluators_project;

ALTER TABLE project_evaluators
    ADD CONSTRAINT fk_project_evaluators_project
    FOREIGN KEY (project_id) REFERENCES projects (id)
    ON DELETE CASCADE;

ALTER TABLE project_members
    DROP CONSTRAINT fk_project_members_project;

ALTER TABLE project_members
    ADD CONSTRAINT fk_project_members_project
    FOREIGN KEY (project_id) REFERENCES projects (id)
    ON DELETE CASCADE;

ALTER TABLE project_files
    DROP CONSTRAINT fk_project_files_project;

ALTER TABLE project_files
    ADD CONSTRAINT fk_project_files_project
    FOREIGN KEY (project_id) REFERENCES projects (id)
    ON DELETE CASCADE;

ALTER TABLE project_modules
    DROP CONSTRAINT fk_project_modules_project;

ALTER TABLE project_modules
    ADD CONSTRAINT fk_project_modules_project
    FOREIGN KEY (project_id) REFERENCES projects (id)
    ON DELETE CASCADE;