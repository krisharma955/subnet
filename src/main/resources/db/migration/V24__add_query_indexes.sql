CREATE INDEX IF NOT EXISTS idx_workspaces_created_by
    ON workspaces (created_by_id);

CREATE INDEX IF NOT EXISTS idx_workspace_members_user_workspace
    ON workspace_members (user_id, workspace_id);

CREATE INDEX IF NOT EXISTS idx_workspace_invitations_workspace_status_created
    ON workspace_invitations (workspace_id, status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_workspace_invitations_invited_by
    ON workspace_invitations (invited_by_id);

CREATE INDEX IF NOT EXISTS idx_channels_workspace_type
    ON channels (workspace_id, type);

CREATE INDEX IF NOT EXISTS idx_channels_workspace_updated
    ON channels (workspace_id, updated_at DESC);

CREATE INDEX IF NOT EXISTS idx_channels_created_by
    ON channels (created_by_id);

CREATE INDEX IF NOT EXISTS idx_channel_members_user_channel
    ON channel_members (user_id, channel_id);

CREATE INDEX IF NOT EXISTS idx_channel_members_added_by
    ON channel_members (added_by_id);

CREATE INDEX IF NOT EXISTS idx_channel_join_requests_channel_user_requested
    ON channel_join_requests (channel_id, user_id, requested_at DESC);

CREATE INDEX IF NOT EXISTS idx_channel_join_requests_pending_channel_requested
    ON channel_join_requests (channel_id, requested_at DESC)
    WHERE status = 'PENDING';

CREATE INDEX IF NOT EXISTS idx_channel_join_requests_user_requested
    ON channel_join_requests (user_id, requested_at DESC);

CREATE INDEX IF NOT EXISTS idx_channel_join_requests_reviewed_by
    ON channel_join_requests (reviewed_by_id);

CREATE INDEX IF NOT EXISTS idx_messages_channel_created
    ON messages (channel_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_messages_parent_created
    ON messages (parent_message_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_messages_sender
    ON messages (sender_id);

CREATE INDEX IF NOT EXISTS idx_message_attachments_message
    ON message_attachments (message_id);

CREATE INDEX IF NOT EXISTS idx_message_attachments_uploaded_by
    ON message_attachments (uploaded_by_id);

CREATE INDEX IF NOT EXISTS idx_polls_channel_created
    ON polls (channel_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_polls_created_by
    ON polls (created_by_id);

CREATE INDEX IF NOT EXISTS idx_poll_options_poll
    ON poll_options (poll_id);

CREATE INDEX IF NOT EXISTS idx_poll_votes_user_option
    ON poll_votes (user_id, poll_option_id);

CREATE INDEX IF NOT EXISTS idx_user_profiles_username_lower
    ON user_profiles (LOWER(username) text_pattern_ops);

CREATE INDEX IF NOT EXISTS idx_calendar_events_workspace_created
    ON calendar_events (workspace_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_calendar_events_created_by_created
    ON calendar_events (created_by_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_calendar_events_personal_owner
    ON calendar_events (personal_owner_id);

CREATE INDEX IF NOT EXISTS idx_calendar_events_assigned_to
    ON calendar_events (assigned_to_id);

CREATE INDEX IF NOT EXISTS idx_calendar_events_approved_by
    ON calendar_events (approved_by_id);

CREATE INDEX IF NOT EXISTS idx_calendar_event_request_workspace_status_created
    ON calendar_event_request (workspace_id, request_status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_calendar_event_request_workspace_requester_created
    ON calendar_event_request (workspace_id, requested_by_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_calendar_event_request_reviewed_by
    ON calendar_event_request (reviewed_by_id);

CREATE INDEX IF NOT EXISTS idx_calendar_event_request_assigned_to
    ON calendar_event_request (assigned_to_id);

CREATE INDEX IF NOT EXISTS idx_meetings_workspace_status_created
    ON meetings (workspace_id, status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_meetings_workspace_scheduled_at
    ON meetings (workspace_id, scheduled_at);

CREATE INDEX IF NOT EXISTS idx_meetings_workspace_effective_time
    ON meetings (workspace_id, (COALESCE(scheduled_at, COALESCE(started_at, created_at))));

CREATE INDEX IF NOT EXISTS idx_meeting_participants_meeting_created
    ON meeting_participants (meeting_id, created_at);

CREATE INDEX IF NOT EXISTS idx_meeting_boards_board_meeting
    ON meeting_boards (board_id, meeting_id);

CREATE INDEX IF NOT EXISTS idx_meeting_boards_meeting_attached
    ON meeting_boards (meeting_id, attached_at);

CREATE INDEX IF NOT EXISTS idx_meeting_boards_attached_by
    ON meeting_boards (attached_by);

CREATE INDEX IF NOT EXISTS idx_meeting_reminders_meeting_status
    ON meeting_reminder_deliveries (meeting_id, status);

CREATE INDEX IF NOT EXISTS idx_meeting_reminders_recipient
    ON meeting_reminder_deliveries (recipient_id);

CREATE INDEX IF NOT EXISTS idx_board_versions_created_by
    ON board_versions (created_by);

CREATE INDEX IF NOT EXISTS idx_board_documents_updated_by
    ON board_documents (updated_by);

CREATE INDEX IF NOT EXISTS idx_workspace_boards_workspace_updated
    ON workspace_boards (workspace_id, updated_at DESC);

CREATE INDEX IF NOT EXISTS idx_workspace_boards_created_by
    ON workspace_boards (created_by);

CREATE INDEX IF NOT EXISTS idx_notifications_actor
    ON notifications (actor_id);

CREATE INDEX IF NOT EXISTS idx_notifications_workspace
    ON notifications (workspace_id);

CREATE INDEX IF NOT EXISTS idx_notifications_channel
    ON notifications (channel_id);

CREATE INDEX IF NOT EXISTS idx_pinned_messages_channel_pinned_at
    ON pinned_messages (channel_id, pinned_at DESC);

CREATE INDEX IF NOT EXISTS idx_pinned_messages_pinned_by
    ON pinned_messages (pinned_by_id);

DROP INDEX IF EXISTS idx_board_versions_board_revision;
DROP INDEX IF EXISTS idx_workspace_boards_workspace_id;
DROP INDEX IF EXISTS idx_meetings_workspace_status;
DROP INDEX IF EXISTS idx_meetings_scheduled_at;
