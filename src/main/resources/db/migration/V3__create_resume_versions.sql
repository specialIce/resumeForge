CREATE TABLE resume_versions
(
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    resume_id      BIGINT       NOT NULL,
    version_number INT          NOT NULL,
    content        JSON         NOT NULL,
    change_summary VARCHAR(255) NULL,
    created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    PRIMARY KEY (id),

    CONSTRAINT uk_resume_versions_resume_version
        UNIQUE (resume_id, version_number),

    CONSTRAINT fk_resume_versions_resume
        FOREIGN KEY (resume_id)
            REFERENCES resumes (id)
            ON DELETE CASCADE
);

CREATE INDEX idx_resume_versions_resume_created_at
    ON resume_versions (resume_id, created_at);