CREATE TABLE message_mentions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    message_id UUID NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
    mentioned_user_id UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uk_message_mention_user UNIQUE (message_id, mentioned_user_id)
);

CREATE INDEX idx_message_mentions_user_message
    ON message_mentions (mentioned_user_id, message_id);
