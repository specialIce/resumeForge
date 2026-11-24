package com.resumeforge.platform.shared.exception;

import com.resumeforge.platform.common.exception.ApiErrorResponse;
import com.resumeforge.platform.resume.application.exception.ResumeNotFoundException;
import com.resumeforge.platform.resume.application.exception.ResumeStateConflictException;
import com.resumeforge.platform.resume.application.exception.ResumeVersionConflictException;
import com.resumeforge.platform.resume.application.exception.ResumeVersionNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    //查询不到
    @ExceptionHandler(ResumeNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleResumeNotFound(
            ResumeNotFoundException exception,
            HttpServletRequest request
    ){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );

        problem.setTitle("简历不存在");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("code","RESUME_NOT_FOUND");

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(problem);
    }

    @ExceptionHandler(ResumeVersionNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleResumeVersionNotFound(
            ResumeVersionNotFoundException exception,
            HttpServletRequest request
    ){
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );

        problemDetail.setTitle("简历版本不存在");
        problemDetail.setInstance(URI.create(request.getRequestURI()));
        problemDetail.setProperty("code","RESUME_VERSION_NOT_FOUND");

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(problemDetail);
    }


    //版本冲突
    @ExceptionHandler({
            ResumeVersionConflictException.class,
            ObjectOptimisticLockingFailureException.class
    })
    public ResponseEntity<ProblemDetail> handleVersionConflict(
            RuntimeException exception,
            HttpServletRequest request
    ){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "简历已被其他操作修改，请刷新后重试"
        );

        problem.setTitle("简历版本冲突");
        problem.setInstance(
                URI.create(request.getRequestURI())
        );

        problem.setProperty(
                "code",
                "RESUME_VERSION_CONFLICT"
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(problem);
    }

    //状态冲突
    @ExceptionHandler(ResumeStateConflictException.class)
    public ResponseEntity<ProblemDetail> handleStatusConflict(
            ResumeStateConflictException exception,
            HttpServletRequest request
    ){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
        );

        problem.setTitle("简历状态冲突");
        problem.setInstance(
                URI.create(request.getRequestURI())
        );
        problem.setProperty(
                "code",
                "RESUME_STATE_CONFLICT"
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(problem);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodValidation(
            HandlerMethodValidationException exception,
            HttpServletRequest request
    ){
        Map<String,String> fieldErrors = new LinkedHashMap<>();
        exception.getParameterValidationResults().forEach(result->{
            String parameterName=result.getMethodParameter().getParameterName();
            String key=parameterName==null?"parameter":parameterName;

            result.getResolvableErrors().forEach(
                    error->
                            fieldErrors.putIfAbsent(key, error.getDefaultMessage())
            );
        });

        return buildBadRequest(
                "请求参数校验失败",
                request,
                fieldErrors
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ){
        Map<String,String> fieldErrors = new LinkedHashMap<>();
        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error->fieldErrors
                        .putIfAbsent(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        return buildBadRequest(
                "请求体校验失败",
                request,
                fieldErrors
        );
    }









    private ResponseEntity<ApiErrorResponse> buildBadRequest(
            String message,
            HttpServletRequest request,
            Map<String,String> fieldErrors
    ){
        HttpStatus status = HttpStatus.BAD_REQUEST;

        ApiErrorResponse response = new ApiErrorResponse(
                OffsetDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                fieldErrors
        );

        return ResponseEntity.status(status).body(response);
    }
}
