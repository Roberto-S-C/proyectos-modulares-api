-- Deleting a question that was already evaluated can't remove the row: COMPLETADO projects keep
-- their evaluations of it. Those questions are retired instead (deleted_at set) and are no longer
-- shown or required in evaluations. Questions that were never evaluated are still deleted for real.
ALTER TABLE module_questions ADD COLUMN deleted_at TIMESTAMP;
