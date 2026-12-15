-- Image bytes live in their own table so loading a user never loads the picture.

CREATE TABLE avatars (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    image_type  VARCHAR(10) NOT NULL,
    size_bytes  INT         NOT NULL,
    uploaded_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_avatars PRIMARY KEY (id)
);

CREATE TABLE avatar_images (
    avatar_id BIGINT     NOT NULL,
    data      MEDIUMBLOB NOT NULL,
    CONSTRAINT pk_avatar_images PRIMARY KEY (avatar_id),
    CONSTRAINT fk_avatar_images_avatar FOREIGN KEY (avatar_id) REFERENCES avatars (id) ON DELETE CASCADE
);

CREATE TABLE users (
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
