DELETE FROM project_evaluators a
    USING project_evaluators b
WHERE a.id > b.id
  AND a.evaluator_id = b.evaluator_id
  AND a.project_id = b.project_id;

ALTER TABLE project_evaluators
    ADD CONSTRAINT uq_project_evaluators_evaluator_project UNIQUE (evaluator_id, project_id);
