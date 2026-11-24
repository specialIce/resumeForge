package com.resumeforge.platform.projectanalysis.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "project_script_generations")
public class ProjectScriptGeneration {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36)
    private String id;

    @Column(name = "analysis_id", nullable = false, updatable = false, length = 36)
    private String analysisId;

    @Column(name = "target_role", nullable = false, updatable = false, length = 80)
    private String targetRole;

    @Column(name = "prompt_version", nullable = false, updatable = false, length = 64)
    private String promptVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "input_snapshot", nullable = false, updatable = false)
    private String inputSnapshot;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private String result;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ProjectScriptGeneration() {
    }

    public ProjectScriptGeneration(
            String analysisId,
            String targetRole,
            String promptVersion,
            String inputSnapshot,
            String result
    ) {
        this.analysisId = analysisId;
        this.targetRole = targetRole;
        this.promptVersion = promptVersion;
        this.inputSnapshot = inputSnapshot;
        this.result = result;
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public String getId() {
        return id;
    }

    public String getTargetRole() {
        return targetRole;
    }

    public String getPromptVersion() {
        return promptVersion;
    }

    public String getInputSnapshot() {
        return inputSnapshot;
    }

    public String getResult() {
        return result;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
