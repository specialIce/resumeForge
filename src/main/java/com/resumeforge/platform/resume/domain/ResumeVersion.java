package com.resumeforge.platform.resume.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

import java.time.Instant;

@Entity
@Table(name = "resume_versions")
public class ResumeVersion {

    private static final int MAX_CHANGE_SUMMARY_LENGTH = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "resume_id", nullable = false, updatable = false)
    private Long resumeId;

    @Column(name = "version_number", nullable = false, updatable = false)
    private int versionNumber;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "content", nullable = false, updatable = false)
    private String content;

    @Column(
            name = "change_summary",
            length = MAX_CHANGE_SUMMARY_LENGTH,
            updatable = false
    )
    private String changeSummary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ResumeVersion() {
    }

    private ResumeVersion(
            Long resumeId,
            int versionNumber,
            JsonNode content,
            String changeSummary
    ) {
        if (resumeId == null || resumeId <= 0) {
            throw new IllegalArgumentException("resumeId必须是正整数");
        }
        if (versionNumber <= 0) {
            throw new IllegalArgumentException("版本号必须大于0");
        }
        if (content == null || !content.isObject()) {
            throw new IllegalArgumentException("简历内容必须是JSON对象");
        }

        this.resumeId = resumeId;
        this.versionNumber = versionNumber;
        this.content = content.toString();
        this.changeSummary = normalizeChangeSummary(changeSummary);
    }

    public static ResumeVersion create(
            Long resumeId,
            int versionNumber,
            JsonNode content,
            String changeSummary
    ) {
        return new ResumeVersion(
                resumeId,
                versionNumber,
                content,
                changeSummary
        );
    }

    @PrePersist
    private void beforeInsert() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    private static String normalizeChangeSummary(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim();
        if (normalized.length() > MAX_CHANGE_SUMMARY_LENGTH) {
            throw new IllegalArgumentException(
                    "版本说明不能超过"
                            + MAX_CHANGE_SUMMARY_LENGTH
                            + "个字符"
            );
        }
        return normalized;
    }

    public Long getId() {
        return id;
    }

    public Long getResumeId() {
        return resumeId;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public String getContent() {
        return content;
    }

    public String getChangeSummary() {
        return changeSummary;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
