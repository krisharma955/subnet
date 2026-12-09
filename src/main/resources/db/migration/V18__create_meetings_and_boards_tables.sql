CREATE TABLE meetings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workspace_id UUID NOT NULL REFERENCES workspaces(id),
    calendar_event_id UUID UNIQUE REFERENCES calendar_events(id),
    host_id UUID NOT NULL REFERENCES users(id),
    title VARCHAR(150) NOT NULL,
    description TEXT,
    room_name VARCHAR(150) NOT NULL UNIQUE,
    status VARCHAR(30) NOT NULL,
    meeting_type VARCHAR(30) NOT NULL,
    scheduled_at TIMESTAMPTZ,
    started_at TIMESTAMPTZ,
    ended_at TIMESTAMPTZ,
    board_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    screen_sharing_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE meeting_participants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id UUID NOT NULL REFERENCES meetings(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id),
    role VARCHAR(30) NOT NULL,
    first_joined_at TIMESTAMPTZ,
    last_joined_at TIMESTAMPTZ,
    last_left_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_meeting_participants_meeting_user UNIQUE (meeting_id, user_id)
);

CREATE TABLE workspace_boards (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workspace_id UUID NOT NULL REFERENCES workspaces(id),
    created_by UUID NOT NULL REFERENCES users(id),
    name VARCHAR(120) NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE board_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    board_id UUID NOT NULL UNIQUE REFERENCES workspace_boards(id) ON DELETE CASCADE,
    elements JSONB NOT NULL,
    app_state JSONB NOT NULL,
    revision BIGINT NOT NULL DEFAULT 0,
    updated_by UUID REFERENCES users(id),
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE board_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    board_id UUID NOT NULL REFERENCES workspace_boards(id) ON DELETE CASCADE,
    revision BIGINT NOT NULL,
    document_snapshot JSONB NOT NULL,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_board_versions_board_revision UNIQUE (board_id, revision)
);

CREATE TABLE meeting_boards (
    meeting_id UUID NOT NULL REFERENCES meetings(id) ON DELETE CASCADE,
    board_id UUID NOT NULL REFERENCES workspace_boards(id),
    attached_by UUID REFERENCES users(id),
    attached_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (meeting_id, board_id)
);

CREATE INDEX idx_meetings_workspace_status ON meetings(workspace_id, status);
CREATE INDEX idx_meetings_scheduled_at ON meetings(scheduled_at);
CREATE INDEX idx_meetings_host_id ON meetings(host_id);
CREATE INDEX idx_meeting_participants_user_meeting ON meeting_participants(user_id, meeting_id);
CREATE INDEX idx_workspace_boards_workspace_id ON workspace_boards(workspace_id);
CREATE INDEX idx_board_versions_board_revision ON board_versions(board_id, revision);
