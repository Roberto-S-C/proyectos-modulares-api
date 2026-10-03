-- Holds the S3 key of a public template file for this file type (e.g. a blank .docx form).
-- Not every file type has a template, so this stays nullable.
ALTER TABLE file_types ADD COLUMN url TEXT;
