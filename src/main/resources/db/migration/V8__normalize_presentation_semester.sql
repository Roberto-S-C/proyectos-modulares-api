CREATE TABLE presentation_semesters (
    id       INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    semester TEXT NOT NULL UNIQUE,
    date     DATE
);

-- projects.presentation_semester (renamed from presentation_date in V7) holds semester codes
-- (e.g. "2026B"), which is what presentation_semesters.semester now represents.
INSERT INTO presentation_semesters (semester)
SELECT DISTINCT presentation_semester
FROM projects
WHERE presentation_semester IS NOT NULL;

ALTER TABLE projects ADD COLUMN presentation_semester_id INTEGER;

UPDATE projects p
SET presentation_semester_id = ps.id
FROM presentation_semesters ps
WHERE ps.semester = p.presentation_semester;

ALTER TABLE projects
    ALTER COLUMN presentation_semester_id SET NOT NULL;

ALTER TABLE projects
    ADD CONSTRAINT fk_projects_presentation_semester
        FOREIGN KEY (presentation_semester_id) REFERENCES presentation_semesters (id);

-- Both superseded by presentation_semesters: the old semester-code column, and the per-project
-- presentation_date column V7 added (never populated - the real date now lives on presentation_semesters).
ALTER TABLE projects DROP COLUMN presentation_semester;
ALTER TABLE projects DROP COLUMN presentation_date;
