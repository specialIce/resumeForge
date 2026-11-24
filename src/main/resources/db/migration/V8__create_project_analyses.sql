CREATE TABLE project_analyses
(
    id              VARCHAR(36)  NOT NULL,
    owner_id        BIGINT       NOT NULL,
    title           VARCHAR(120) NOT NULL,
    source_text     TEXT         NOT NULL,
    candidates      JSON         NOT NULL,
    confirmed_lines JSON         NOT NULL,
    lock_version    BIGINT       NOT NULL,

    PRIMARY KEY (id),
    INDEX idx_project_analyses_owner (owner_id),
    CONSTRAINT fk_project_analyses_owner
        FOREIGN KEY (owner_id) REFERENCES users (id)
            ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;