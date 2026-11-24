package com.resumeforge.platform.resume.api.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record GenerateResumeDraftRequest(
        @NotNull(message = "请提交问答内容")
        @Valid
        Answers answers
) {
    public record Answers(
            @NotBlank(message = "姓名不能为空")
            String fullName,

            @Email(message = "邮箱格式不正确")
            String email,

            String phone,
            String summary,
            String school,
            String major,
            String company,
            String jobRole,
            String jobHighlights,
            String projectName,
            String projectRole,
            String projectHighlights,
            String skills
    ) {
    }
}
