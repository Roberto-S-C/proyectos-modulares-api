-- Notifications sent by an account, and the accounts that receive each one.
CREATE TABLE notifications (
    id         INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title      VARCHAR(100) NOT NULL,
    content    VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    sender_id  TEXT NOT NULL,

    CONSTRAINT fk_notifications_sender
        FOREIGN KEY (sender_id) REFERENCES accounts (id)
        ON DELETE CASCADE
);

CREATE TABLE notifications_receivers (
    id              INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    notification_id INTEGER NOT NULL,
    receiver_id     TEXT NOT NULL,

    CONSTRAINT fk_notifications_receivers_notification
        FOREIGN KEY (notification_id) REFERENCES notifications (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_notifications_receivers_receiver
        FOREIGN KEY (receiver_id) REFERENCES accounts (id)
        ON DELETE CASCADE,
    -- An account receives a notification only once
    CONSTRAINT uq_notifications_receivers_notification_receiver
        UNIQUE (notification_id, receiver_id)
);

-- A receiver's notification list
CREATE INDEX idx_notifications_receivers_receiver ON notifications_receivers (receiver_id);
