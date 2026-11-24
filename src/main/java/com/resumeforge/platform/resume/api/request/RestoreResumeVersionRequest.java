package com.resumeforge.platform.resume.api.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record RestoreResumeVersionRequest (
        @NotNull(message = "简历锁版本不能为空")
        @PositiveOrZero(message = "简历锁版本不能小于0")
        Long expectedLockVersion
){
}
