CREATE TABLE career_profiles
(
    owner_id     BIGINT      NOT NULL,
    content      JSON        NOT NULL,
    lock_version BIGINT      NOT NULL,
    updated_at   DATETIME(6) NOT NULL,

    PRIMARY KEY (owner_id),
    CONSTRAINT fk_career_profiles_owner
        FOREIGN KEY (owner_id) REFERENCES users (id)
            ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;