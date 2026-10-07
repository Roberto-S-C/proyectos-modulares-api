-- A project can now add modules in later semesters (e.g. 2 modules in 2026B, 1 more in 2027A).
-- project_modules.presentation_semester_id tracks which semester a module is currently
-- scheduled for (null for NA modules, which aren't scheduled at all).
ALTER TABLE project_modules
    ADD COLUMN presentation_semester_id INTEGER
    REFERENCES presentation_semesters (id);

UPDATE project_modules pm
SET presentation_semester_id = p.presentation_semester_id
FROM projects p
WHERE pm.project_id = p.id
  AND pm.status <> 'NA';

-- project_module_evaluation / project_module_preevaluation get their own stamp of which
-- semester the (pre)evaluation happened in, so an evaluator who already evaluated a project
-- can still evaluate it again once it's carried into a later semester.
ALTER TABLE project_module_evaluation
    ADD COLUMN presentation_semester_id INTEGER
    REFERENCES presentation_semesters (id);

UPDATE project_module_evaluation pme
SET presentation_semester_id = p.presentation_semester_id
FROM project_modules pm
JOIN projects p ON p.id = pm.project_id
WHERE pme.project_module_id = pm.id;

ALTER TABLE project_module_preevaluation
    ADD COLUMN presentation_semester_id INTEGER
    REFERENCES presentation_semesters (id);

UPDATE project_module_preevaluation pmp
SET presentation_semester_id = p.presentation_semester_id
FROM project_modules pm
JOIN projects p ON p.id = pm.project_id
WHERE pmp.project_module_id = pm.id;
