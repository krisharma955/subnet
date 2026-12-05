ALTER TABLE users
    ALTER COLUMN password DROP NOT NULL;

ALTER TABLE users
    ADD COLUMN clerk_user_id VARCHAR(255);

CREATE UNIQUE INDEX uk_users_clerk_user_id
    ON users (clerk_user_id)
    WHERE clerk_user_id IS NOT NULL;
