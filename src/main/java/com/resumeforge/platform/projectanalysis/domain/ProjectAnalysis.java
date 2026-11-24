package com.resumeforge.platform.projectanalysis.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "project_analyses")
public class ProjectAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36)
    private String id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private Long ownerId;

    @Column(nullable = false, length = 120, updatable = false)
    private String title;

    @Column(name = "source_text", nullable = false, updatable = false, columnDefinition = "TEXT")
    private String sourceText;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private String candidates;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "confirmed_lines", nullable = false)
    private String confirmedLines;

    @Version
    @Column(name = "lock_version", nullable = false)
    private Long version;

    protected ProjectAnalysis() {
    }

    public ProjectAnalysis(Long ownerId, String title, String sourceText, String candidates) {
        this.ownerId = ownerId;
        this.title = title;
        this.sourceText = sourceText;
        this.candidates = candidates;
        this.confirmedLines = "[]";
    }

    public void confirm(String confirmedLines) {
        this.confirmedLines = confirmedLines;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSourceText() {
        return sourceText;
    }

    public String getCandidates() {
        return candidates;
    }

    public String getConfirmedLines() {
        return confirmedLines;
    }

    public Long getVersion() {
        return version;
    }
}
