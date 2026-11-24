package com.resumeforge.platform.resume.api.response;

import tools.jackson.databind.JsonNode;

import java.time.Instant;

public record ResumeVersionWriteResponse(
        int versionNumber,
        JsonNode content,
        String changeSummary,
        Instant createAt,
        long lockVersion
) {
    public static ResumeVersionWriteResponse from(
            ResumeVersionResponse snapshot,
            long lockVersion
    ) {
        return new ResumeVersionWriteResponse(
                snapshot.versionNumber(),
                snapshot.content(),
                snapshot.changeSummary(),
                snapshot.createdAt(),
                lockVersion
        );
    }
}
