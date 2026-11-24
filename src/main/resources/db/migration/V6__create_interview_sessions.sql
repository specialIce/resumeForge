CREATE TABLE interview_sessions
(
    id                    VARCHAR(36) NOT NULL,
    owner_id              BIGINT      NOT NULL,
    questionnaire_version INT       NOT NULL,
    answers               JSON        NOT NULL,
    updated_at            DATETIME(6) NOT NULL,

    PRIMARY KEY (id),
    INDEX idx_interview_sessions_owner_updated (owner_id, updated_at, id),
    CONSTRAINT fk_interview_sessions_owner
        FOREIGN KEY (owner_id) REFERENCES users (id)
            ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;