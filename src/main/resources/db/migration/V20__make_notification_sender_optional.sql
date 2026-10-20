-- System notifications (project and account events) have no sender.
ALTER TABLE notifications ALTER COLUMN sender_id DROP NOT NULL;
