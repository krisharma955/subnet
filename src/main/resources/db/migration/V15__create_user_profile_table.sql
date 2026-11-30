CREATE TABLE user_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE REFERENCES users(id),
    username VARCHAR(100) NOT NULL UNIQUE,
    bio TEXT NOT NULL,
    avatar_type VARCHAR(40) NOT NULL DEFAULT 'GENERATED',
    avatar_key VARCHAR(500),
    avatar_seed VARCHAR(500),
    banner_key VARCHAR(500),
    website VARCHAR(225),
    location VARCHAR(225),
    custom_status VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);