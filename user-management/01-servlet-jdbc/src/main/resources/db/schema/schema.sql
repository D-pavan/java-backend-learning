-- Run at every startup. Times are UTC. Don't put semicolons in comments: the file is split on them.

CREATE TABLE IF NOT EXISTS avatars (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    image_type  VARCHAR(10) NOT NULL,
    size_bytes  INT         NOT NULL,
    data        MEDIUMBLOB  NOT NULL,
    uploaded_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_avatars PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(10)  NOT NULL,
    active        BOOLEAN      NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    avatar_id     BIGINT       NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT fk_users_avatar FOREIGN KEY (avatar_id) REFERENCES avatars (id) ON DELETE SET NULL
);
