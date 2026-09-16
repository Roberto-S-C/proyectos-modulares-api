ALTER TABLE projects RENAME COLUMN presentation_date TO presentation_semester;

ALTER TABLE projects ADD COLUMN presentation_date DATE;
