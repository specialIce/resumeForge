ALTER TABLE resumes
    ADD COLUMN active_default_owner_id BIGINT
        GENERATED ALWAYS AS (
            CASE
                WHEN is_default = TRUE
                    AND deleted_at IS NULL
                    THEN owner_id
                ELSE NULL
                END
            ) STORED,
    ADD CONSTRAINT uk_resumes_one_active_default_per_owner
        UNIQUE (active_default_owner_id);