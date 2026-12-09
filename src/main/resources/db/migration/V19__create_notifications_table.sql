CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient_id UUID NOT NULL REFERENCES users(id),
    actor_id UUID REFERENCES users(id),
    type VARCHAR(50) NOT NULL,
    title VARCHAR(225) NOT NULL,
    description TEXT,
    notification_reference_type VARCHAR(225) NOT NULL,
    reference_id UUID NOT NULL,
    workspace_id UUID REFERENCES workspaces(id),
    channel_id UUID REFERENCES channels(id),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT chk_notification_read_at
            CHECK (
                (is_read = FALSE AND read_at IS NULL)
                OR
                (is_read = TRUE AND read_at IS NOT NULL)
            )
);

CREATE TABLE meeting_reminder_deliveries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id UUID NOT NULL REFERENCES meetings(id),
    recipient_id UUID NOT NULL REFERENCES users(id),
    reminder_offset_minutes INT NOT NULL DEFAULT 10,
    scheduled_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(225) NOT NULL DEFAULT 'PENDING',
    attempts INT NOT NULL DEFAULT 0,
    last_error TEXT,
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uk_meeting_reminder_recipient_offset
            UNIQUE (
                meeting_id,
                recipient_id,
                reminder_offset_minutes
            ),
    CONSTRAINT chk_reminder_offset CHECK (reminder_offset_minutes > 0),
    CONSTRAINT chk_reminder_attempts CHECK (attempts >= 0)
);