package com.resumeforge.platform.resume.api.response;

import com.resumeforge.platform.resume.domain.ResumeVersion;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

public record ResumeVersionResponse(
        int versionNumber,
        tools.jackson.databind.JsonNode content,
        String changeSummary,
        Instant createdAt
) {


    public static ResumeVersionResponse from(
            ResumeVersion version,
            JsonMapper jsonMapper
    ){
        return new ResumeVersionResponse(
                version.getVersionNumber(),
                jsonMapper.readTree(version.getContent()),
                version.getChangeSummary(),
                version.getCreatedAt()
        );
    }
}
