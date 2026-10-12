-- presentation_semesters.date was the evaluation (presentation) day. Each semester now also has
-- a preevaluation day, which is when the module registration window for that semester closes.
ALTER TABLE presentation_semesters RENAME COLUMN date TO evaluation_date;

ALTER TABLE presentation_semesters ADD COLUMN preevaluation_date DATE;
