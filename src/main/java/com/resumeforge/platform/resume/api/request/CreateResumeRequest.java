package com.resumeforge.platform.resume.api.request;

import jakarta.validation.constraints.Size;

public record CreateResumeRequest(@Size(max = 120, message = "简历名称不能超过120个字符") String title) {}
