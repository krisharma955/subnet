ALTER TABLE channel_join_requests
    DROP CONSTRAINT uk_channel_id_user_id;

CREATE UNIQUE INDEX uk_channel_join_requests_pending
    ON channel_join_requests (channel_id, user_id)
    WHERE status = 'PENDING';
