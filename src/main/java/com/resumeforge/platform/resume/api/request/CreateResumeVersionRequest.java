package com.resumeforge.platform.resume.api.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public record CreateResumeVersionRequest(
        @NotNull(message = "简历内容不能为空")
        JsonNode content,

        @Size(max = 255, message = "版本说明不能超过255个字符")
        String changeSummary,

        @NotNull(message = "简历锁版本不能为空")
        @PositiveOrZero(message = "简历锁版本不能小于0")
        Long expectedLockVersion
) {
    @AssertTrue(message = "简历内容必须是JSON对象")
    public boolean isContentObject() {
        return content == null || content.isObject();
    }
}
