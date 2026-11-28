CREATE TABLE message_attachments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    message_id UUID NOT NULL REFERENCES messages(id),
    uploaded_by_id UUID NOT NULL REFERENCES users(id),
    original_file_name VARCHAR(225) NOT NULL,
    stored_file_name VARCHAR(225) NOT NULL UNIQUE,
    object_key VARCHAR(1024) NOT NULL UNIQUE,
    content_type VARCHAR(225) NOT NULL,
    file_size BIGINT NOT NULL,
    uploaded_at TIMESTAMPTZ NOT NULL
);
