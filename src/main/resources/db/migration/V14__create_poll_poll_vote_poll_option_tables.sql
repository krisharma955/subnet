CREATE TABLE polls (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    channel_id UUID NOT NULL REFERENCES channels(id),
    created_by_id UUID NOT NULL REFERENCES users(id),
    question VARCHAR(500) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    multiple_choice BOOL NOT NULL DEFAULT FALSE,
    anonymous BOOL NOT NULL DEFAULT FALSE,
    status VARCHAR(225) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT chk_poll_status CHECK (status IN ('ACTIVE', 'CLOSED'))
);

CREATE TABLE poll_options (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    poll_id UUID NOT NULL REFERENCES polls(id) ON DELETE CASCADE,
    option_text VARCHAR(225) NOT NULL
);

CREATE TABLE poll_votes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    poll_option_id UUID NOT NULL REFERENCES poll_options(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uk_poll_option_user UNIQUE (poll_option_id, user_id)
);