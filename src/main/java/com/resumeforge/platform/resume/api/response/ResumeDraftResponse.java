package com.resumeforge.platform.resume.api.response;

import tools.jackson.databind.JsonNode;

public record ResumeDraftResponse(
        JsonNode content
) {
}
