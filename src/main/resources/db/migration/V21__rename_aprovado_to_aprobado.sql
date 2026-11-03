-- APROVADO was a typo of APROBADO. The status enums are stored by name, so the rows that
-- already hold the old value are renamed along with the code.
UPDATE projects        SET status = 'APROBADO' WHERE status = 'APROVADO';
UPDATE project_modules SET status = 'APROBADO' WHERE status = 'APROVADO';
UPDATE project_files   SET status = 'APROBADO' WHERE status = 'APROVADO';
UPDATE file_reviews    SET status = 'APROBADO' WHERE status = 'APROVADO';
