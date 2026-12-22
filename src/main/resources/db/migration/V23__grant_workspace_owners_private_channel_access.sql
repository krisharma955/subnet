INSERT INTO channel_members (channel_id, user_id, role, added_by_id, joined_at)
SELECT channel.id, workspace_member.user_id, 'MEMBER', NULL, CURRENT_TIMESTAMP
FROM channels channel
JOIN workspace_members workspace_member
  ON workspace_member.workspace_id = channel.workspace_id
WHERE channel.type = 'PRIVATE'
  AND workspace_member.role = 'OWNER'
ON CONFLICT (channel_id, user_id) DO NOTHING;

UPDATE channel_join_requests request
SET status = 'CANCELLED',
    reviewed_at = COALESCE(request.reviewed_at, CURRENT_TIMESTAMP)
FROM channels channel
JOIN workspace_members workspace_member
  ON workspace_member.workspace_id = channel.workspace_id
WHERE request.channel_id = channel.id
  AND request.user_id = workspace_member.user_id
  AND channel.type = 'PRIVATE'
  AND workspace_member.role = 'OWNER'
  AND request.status = 'PENDING';
