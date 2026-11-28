CREATE TABLE pinned_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    channel_id UUID NOT NULL REFERENCES channels(id),
    message_id UUID NOT NULL REFERENCES messages(id),
    pinned_by_id UUID NOT NULL REFERENCES users(id),
    pinned_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uk_channel_messages UNIQUE(channel_id, message_id)
);