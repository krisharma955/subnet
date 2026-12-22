CREATE INDEX idx_notifications_recipient_created_at
    ON notifications (recipient_id, created_at DESC);

CREATE INDEX idx_notifications_unread_recipient
    ON notifications (recipient_id)
    WHERE is_read = FALSE;

CREATE INDEX idx_meeting_reminders_due
    ON meeting_reminder_deliveries (status, scheduled_at);
