package com.resumeforge.platform.careerprofile.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "career_profiles")
public class CareerProfile {

    @Id
    @Column(name = "owner_id", nullable = false, updatable = false)
    private Long ownerId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String content;

    @Version
    @Column(name = "lock_version", nullable = false)
    private Long version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CareerProfile() {
    }

    public static CareerProfile create(Long ownerId, String content) {
        CareerProfile profile = new CareerProfile();
        profile.ownerId = ownerId;
        profile.replaceContent(content);
        return profile;
    }

    public void replaceContent(String content) {
        this.content = content;
        this.updatedAt = Instant.now();
    }

    public String getContent() {
        return content;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
