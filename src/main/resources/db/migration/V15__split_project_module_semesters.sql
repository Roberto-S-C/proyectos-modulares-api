-- project_modules.presentation_semester_id was doing two jobs. The semester rollover re-stamps
-- every presented module with the new semester, which made it impossible to tell a module added
-- this semester from one carried over to be preevaluated again. They're now separate:
--   evaluation_semester_id: the semester the module is currently presented/evaluated in
--   created_semester_id:    the semester the module was added to the project (NA -> REVISION),
--                           never touched by the rollover
ALTER TABLE project_modules RENAME COLUMN presentation_semester_id TO evaluation_semester_id;

ALTER TABLE project_modules
    ADD COLUMN created_semester_id INTEGER
    REFERENCES presentation_semesters (id);

UPDATE project_modules
SET created_semester_id = evaluation_semester_id
WHERE status <> 'NA';
