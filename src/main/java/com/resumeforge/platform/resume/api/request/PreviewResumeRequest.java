package com.resumeforge.platform.resume.api.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

public record PreviewResumeRequest(
        @NotNull(message = "请提交简历内容")
        JsonNode content
) {
    @AssertTrue(message = "简历内容必须是 JSON 对象")
    public boolean isContentObject() {
        return content == null || content.isObject();
    }
}
