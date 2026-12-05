
CREATE TABLE calendar_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title VARCHAR(255) NOT NULL,
    description TEXT,
    scope VARCHAR(255) NOT NULL,
    type VARCHAR(255) NOT NULL,
    status VARCHAR(255) NOT NULL DEFAULT 'SCHEDULED',
    created_by_id UUID NOT NULL REFERENCES users(id),
    personal_owner_id UUID REFERENCES users(id),
    workspace_id UUID REFERENCES workspaces(id),
    assigned_to_id UUID REFERENCES users(id),
    approved_by_id UUID REFERENCES users(id),
    start_at TIMESTAMP WITH TIME ZONE NOT NULL,
    end_at TIMESTAMP WITH TIME ZONE NOT NULL,
    all_day BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE calendar_event_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    calendar_event_id UUID UNIQUE REFERENCES calendar_events(id),
    workspace_id UUID NOT NULL REFERENCES workspaces(id),
    requested_by_id UUID NOT NULL REFERENCES users(id),
    reviewed_by_id UUID REFERENCES users(id),
    title VARCHAR(255) NOT NULL,
    description TEXT,
    type VARCHAR(255) NOT NULL,
    assigned_to_id UUID REFERENCES users(id),
    start_at TIMESTAMP WITH TIME ZONE NOT NULL,
    end_at TIMESTAMP WITH TIME ZONE NOT NULL,
    all_day BOOLEAN NOT NULL DEFAULT FALSE,
    request_status VARCHAR(255) NOT NULL DEFAULT 'PENDING',
    review_comment VARCHAR(500),
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);


