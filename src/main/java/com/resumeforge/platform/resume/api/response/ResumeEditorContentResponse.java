package com.resumeforge.platform.resume.api.response;

import tools.jackson.databind.JsonNode;

public record ResumeEditorContentResponse (
        String publicId,
        long lockVersion,
        int contentVersion,
        JsonNode content
){
}
