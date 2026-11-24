package com.resumeforge.platform.account.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.web.csrf.CsrfException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import java.io.IOException;

public class AccountSecurityErrors {
    private final JacksonJsonHttpMessageConverter converter =
            new JacksonJsonHttpMessageConverter();

    public void authenticationRequired(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {
        write(response, HttpStatus.UNAUTHORIZED,
                "AUTH_REQUIRED","请先登录");
    }

    public void loginFailed(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {
        if(exception instanceof AuthenticationServiceException){
            write(response, HttpStatus.INTERNAL_SERVER_ERROR,
                    "AUTH_SERVICE_ERROR", "暂时无法登录，请稍后再试。");
            return;
        }

        write(response, HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS", "邮箱或密码错误。");
    }

    public void accessDenied(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception
    ) throws IOException {
        if(exception instanceof CsrfException) {
            write(response, HttpStatus.FORBIDDEN,
                    "CSRF_INVALID", "请重新获取 CSRF 令牌后再提交。");
            return;
        }
        write(response, HttpStatus.FORBIDDEN,
                "ACCESS_DENIED", "当前账号无权执行此操作。");
    }

    private void write(
            HttpServletResponse response,
            HttpStatus status,
            String code,
            String detail
    ) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);

        response.setStatus(status.value());
        converter.write(problem, MediaType.APPLICATION_PROBLEM_JSON,
                new ServletServerHttpResponse(response));
    }
}
