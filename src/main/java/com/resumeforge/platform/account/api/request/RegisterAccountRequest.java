package com.resumeforge.platform.account.api.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.CodePointLength;

import java.util.Locale;

public record RegisterAccountRequest(
        @NotBlank(message = "邮箱不能为空")
        @Email(message = "邮箱格式不正确")
        @Size(max = 254, message = "邮箱不能超过 254 个字符")
        String email,

        @NotBlank(message = "密码不能为空")
        @CodePointLength(min = 15, max = 128, message = "密码长度必须为 15 到 128 个字符")
        String password
) {
    public RegisterAccountRequest{
        if(email!=null){
            email = email.strip().toLowerCase(Locale.ROOT);
        }
    }
}
