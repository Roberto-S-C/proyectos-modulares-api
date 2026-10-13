-- Deleting a module that has already been preevaluated or evaluated can't remove the row: the
-- COMPLETADO projects that used it keep their project_modules, preevaluations and evaluations.
-- Those modules are retired instead (deleted_at set) and hidden from the catalog. Modules that
-- were never preevaluated or evaluated are still deleted for real.
ALTER TABLE modules ADD COLUMN deleted_at TIMESTAMP;
