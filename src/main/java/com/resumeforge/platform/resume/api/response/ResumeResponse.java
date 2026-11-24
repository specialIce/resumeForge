package com.resumeforge.platform.resume.api.response;

import com.resumeforge.platform.resume.domain.Resume;
import com.resumeforge.platform.resume.domain.ResumeStatus;

import java.time.Instant;

public record ResumeResponse(
        String publicId,
        String title,
        ResumeStatus status,
        boolean defaultResume,
        long version,
        Instant lastEditedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static ResumeResponse from(Resume resume){
        return new ResumeResponse(
                resume.getPublicId(),
                resume.getTitle(),
                resume.getStatus(),
                resume.isDefaultResume(),
                resume.getLockVersion(),
                resume.getLastEditedAt(),
                resume.getCreatedAt(),
                resume.getUpdatedAt()
        );
    }

}
