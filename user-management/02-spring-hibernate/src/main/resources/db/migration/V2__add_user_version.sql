-- Optimistic locking (User.version)
ALTER TABLE users ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
