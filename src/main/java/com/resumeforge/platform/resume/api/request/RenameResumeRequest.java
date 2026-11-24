package com.resumeforge.platform.resume.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record RenameResumeRequest (
    @NotBlank(message = "简历名称不能为空")
    @Size(max=120,message = "简历名称不能超过120个字符")
    String title,

    @NotNull(message = "版本号不能为空")
    @PositiveOrZero(message = "版本号不能小于0")
    Long version
){

}
