ALTER TABLE workspace_members
    DROP CONSTRAINT IF EXISTS workspace_members_workspace_id_fkey;
ALTER TABLE workspace_members
    ADD CONSTRAINT workspace_members_workspace_id_fkey
    FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE;

ALTER TABLE workspace_invitations
    DROP CONSTRAINT IF EXISTS workspace_invitations_workspace_id_fkey;
ALTER TABLE workspace_invitations
    ADD CONSTRAINT workspace_invitations_workspace_id_fkey
    FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE;

ALTER TABLE channels
    DROP CONSTRAINT IF EXISTS channels_workspace_id_fkey;
ALTER TABLE channels
    ADD CONSTRAINT channels_workspace_id_fkey
    FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE;

ALTER TABLE channel_members
    DROP CONSTRAINT IF EXISTS channel_members_channel_id_fkey;
ALTER TABLE channel_members
    ADD CONSTRAINT channel_members_channel_id_fkey
    FOREIGN KEY (channel_id) REFERENCES channels(id) ON DELETE CASCADE;

ALTER TABLE channel_join_requests
    DROP CONSTRAINT IF EXISTS channel_join_requests_channel_id_fkey;
ALTER TABLE channel_join_requests
    ADD CONSTRAINT channel_join_requests_channel_id_fkey
    FOREIGN KEY (channel_id) REFERENCES channels(id) ON DELETE CASCADE;

ALTER TABLE messages
    DROP CONSTRAINT IF EXISTS messages_channel_id_fkey;
ALTER TABLE messages
    ADD CONSTRAINT messages_channel_id_fkey
    FOREIGN KEY (channel_id) REFERENCES channels(id) ON DELETE CASCADE;

ALTER TABLE messages
    DROP CONSTRAINT IF EXISTS messages_parent_message_id_fkey;
ALTER TABLE messages
    ADD CONSTRAINT messages_parent_message_id_fkey
    FOREIGN KEY (parent_message_id) REFERENCES messages(id) ON DELETE CASCADE;

ALTER TABLE message_reactions
    DROP CONSTRAINT IF EXISTS message_reactions_message_id_fkey;
ALTER TABLE message_reactions
    ADD CONSTRAINT message_reactions_message_id_fkey
    FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE CASCADE;
