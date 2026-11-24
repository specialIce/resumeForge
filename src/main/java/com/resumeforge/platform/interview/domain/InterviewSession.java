package com.resumeforge.platform.interview.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "interview_sessions")
public class InterviewSession {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36)
    private String id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private Long ownerId;

    @Column(name = "questionnaire_version", nullable = false, updatable = false)
    private int questionnaireVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String answers;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InterviewSession() {
    }

    private InterviewSession(Long ownerId, int questionnaireVersion) {
        this.ownerId = ownerId;
        this.questionnaireVersion = questionnaireVersion;
        this.answers = "{}";
        this.updatedAt = Instant.now();
    }

    public static InterviewSession start(Long ownerId, int questionnaireVersion) {
        return new InterviewSession(ownerId, questionnaireVersion);
    }

    public void updateAnswers(String answers) {
        this.answers = answers;
        this.updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public int getQuestionnaireVersion() {
        return questionnaireVersion;
    }

    public String getAnswers() {
        return answers;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
