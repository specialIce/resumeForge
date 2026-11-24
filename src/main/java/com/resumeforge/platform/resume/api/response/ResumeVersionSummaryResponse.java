package com.resumeforge.platform.resume.api.response;

import com.resumeforge.platform.resume.domain.ResumeVersion;

import java.time.Instant;

public record ResumeVersionSummaryResponse(
        int versionNumber,
        String changeSummary,
        Instant createdAt
) {
    public static ResumeVersionSummaryResponse from(ResumeVersion version) {
        return new ResumeVersionSummaryResponse(
                version.getVersionNumber(),
                version.getChangeSummary(),
                version.getCreatedAt()
        );
    }
}
