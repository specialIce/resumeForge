package com.resumeforge.platform.account.security;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.lang.annotation.*;

@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@AuthenticationPrincipal(expression = "accountId", errorOnInvalidType = true)
public @interface CurrentAccountId {
}
