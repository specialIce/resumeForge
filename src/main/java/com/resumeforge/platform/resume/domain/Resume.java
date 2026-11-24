package com.resumeforge.platform.resume.domain;

import com.resumeforge.platform.resume.application.exception.ResumeNotFoundException;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "resumes")
public class Resume {
    private static final String DEFAULT_TITLE="未命名简历";
    private static final int MAX_TITLE_LENGTH=120;
    private static final String COPY_TITLE_SUFFIX = " - 副本";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "public_id",
            nullable = false,
            unique = true,
            updatable = false,
            length = 36
    )
    private String publicId;

    @Column(
            name = "owner_id",
            nullable = false,
            updatable = false
    )
    private Long ownerId;

    @Column(
            name = "title",
            nullable = false,
            length = MAX_TITLE_LENGTH
    )
    private String title;

    @Enumerated(EnumType.STRING) //??
    @Column(
            name = "status",
            nullable = false,
            length = 20
    )
    private ResumeStatus status;

    @Column(
            name = "is_default",
            nullable = false
    )
    private boolean defaultResume;

    @Version //??
    @Column(
            name = "lock_version",
            nullable = false
    )
    private long lockVersion;

    @Column(
            name = "last_edited_at",
            nullable = false
    )
    private Instant lastEditedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt; //Instant ??

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private Instant updatedAt;

    protected Resume(){}

    private Resume(Long ownerId, String title) {
        if (ownerId == null || ownerId <= 0) {
            throw new IllegalArgumentException("ownerId必须是正整数");
        }

        this.publicId = UUID.randomUUID().toString();
        this.ownerId = ownerId;
        this.title = normalizeTitle(title);
        this.status = ResumeStatus.DRAFT;
        this.defaultResume = false;
    }

    public static Resume create(Long ownerId, String title) {
        return new Resume(ownerId, title);
    }

    public void rename(String newTitle) {
        ensureNotDeleted();
        this.title = normalizeTitle(newTitle);
    }

    public void activate() {
        ensureNotDeleted();
        this.status = ResumeStatus.ACTIVE;
    }

    public void archive() {
        ensureNotDeleted();
        this.status = ResumeStatus.ARCHIVED;
        this.defaultResume = false;
    }

    public void markAsDefault() {
        ensureNotDeleted();
        this.defaultResume = true;
    }

    public void removeDefault() {
        this.defaultResume = false;
    }

    public void markEdited() {
        ensureNotDeleted();
        this.lastEditedAt = Instant.now();//??
    }

    public void softDelete() {
        ensureNotDeleted();
        this.deletedAt = Instant.now();
        this.defaultResume = false;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    private void ensureNotDeleted() {
        if (isDeleted()) {
            throw new IllegalStateException("已删除的简历不能继续修改");
        }
    }

    private static String normalizeTitle(String value) {
        if (value == null || value.isBlank()) {
            return DEFAULT_TITLE;
        }

        String normalized = value.trim();

        if (normalized.length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException(
                    "简历名称不能超过" + MAX_TITLE_LENGTH + "个字符"
            );
        }

        return normalized;
    }

    @PrePersist // ??
    private void beforeInsert() {
        Instant now = Instant.now(); // ??

        if (createdAt == null) {
            createdAt = now;
        }

        if (updatedAt == null) {
            updatedAt = now;
        }

        if (lastEditedAt == null) {
            lastEditedAt = now;
        }
    }

    @PreUpdate
    private void beforeUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getPublicId() {
        return publicId;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getTitle() {
        return title;
    }

    public ResumeStatus getStatus() {
        return status;
    }

    public boolean isDefaultResume() {
        return defaultResume;
    }

    public long getLockVersion() {
        return lockVersion;
    }

    public Instant getLastEditedAt() {
        return lastEditedAt;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Resume copyAsNew(){
        ensureNotDeleted();

        String copyTitle=buildCopyTitle(getTitle());

        return Resume.create(ownerId,copyTitle);
    }

    private static String buildCopyTitle(String sourceTitle){
        int maximumSourceLength=MAX_TITLE_LENGTH-COPY_TITLE_SUFFIX.length();

        String shortenedTitle = sourceTitle.length() > maximumSourceLength
                ? sourceTitle.substring(0, maximumSourceLength)
                : sourceTitle;

        return shortenedTitle+COPY_TITLE_SUFFIX;
    }
}
