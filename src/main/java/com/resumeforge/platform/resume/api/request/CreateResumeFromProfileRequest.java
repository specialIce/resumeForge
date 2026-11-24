package com.resumeforge.platform.resume.api.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateResumeFromProfileRequest (
        @Size(max = 120, message = "简历名称不能超过 120 个字符")
        String title,

        @NotNull(message = "请提供档案版本")
        @PositiveOrZero(message = "档案版本不能小于 0")
        Long expectedProfileVersion
) {
}
