CREATE TABLE resumes
(
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    public_id      VARCHAR(36)   NOT NULL,
    owner_id       BIGINT        NOT NULL,
    title          VARCHAR(120)  NOT NULL,
    status         VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
    is_default     BOOLEAN       NOT NULL DEFAULT FALSE,
    lock_version   BIGINT        NOT NULL DEFAULT 0,
    last_edited_at DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    deleted_at     DATETIME(6)   NULL,
    created_at     DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
                                             ON UPDATE CURRENT_TIMESTAMP(6),

    PRIMARY KEY (id),
    CONSTRAINT uk_resumes_public_id UNIQUE (public_id),

    INDEX idx_resumes_owner_deleted_updated
        (owner_id, deleted_at, updated_at),

    INDEX idx_resumes_owner_default
        (owner_id, is_default, deleted_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;