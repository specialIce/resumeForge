package com.resumeforge.platform.careerprofile.api;

import tools.jackson.databind.JsonNode;

import java.time.Instant;

public record CareerProfileResponse(
        boolean exists,
        Long version,
        JsonNode content,
        Instant updatedAt
) {
}
