CREATE TABLE project_script_generations
(
    id             VARCHAR(36) NOT NULL,
    analysis_id    VARCHAR(36) NOT NULL,
    target_role    VARCHAR(80) NOT NULL,
    prompt_version VARCHAR(64) NOT NULL,
    input_snapshot JSON        NOT NULL,
    result         JSON        NOT NULL,
    created_at     DATETIME(6) NOT NULL,

    PRIMARY KEY (id),
    INDEX idx_script_generations_analysis_created
        (analysis_id, created_at, id),
    CONSTRAINT fk_script_generations_analysis
        FOREIGN KEY (analysis_id) REFERENCES project_analyses (id)
            ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;