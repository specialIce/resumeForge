package com.resumeforge.platform.projectanalysis.api;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;

public record ProjectScriptResponse(
        String id,
        String targetRole,
        String promptVersion,
        Instant createdAt,
        String mode,
        long analysisVersion,
        List<Integer> usedLines,
        String text,
        JsonNode inputSnapshot
) {
}