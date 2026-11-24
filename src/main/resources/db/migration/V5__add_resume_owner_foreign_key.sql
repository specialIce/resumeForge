ALTER TABLE resumes
    ADD CONSTRAINT fk_resumes_owner
        FOREIGN KEY (owner_id)
            REFERENCES users (id)
            ON DELETE RESTRICT;