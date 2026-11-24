package com.resumeforge.platform.projectanalysis.api;

import com.resumeforge.platform.account.security.CurrentAccountId;
import com.resumeforge.platform.projectanalysis.application.ProjectAnalysisService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/project-analyses")
public class ProjectAnalysisController {

    private final ProjectAnalysisService service;

    public ProjectAnalysisController(ProjectAnalysisService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ProjectAnalysisResponse> create(
            @CurrentAccountId Long ownerId, @Valid @RequestBody CreateRequest request
    ) {
        ProjectAnalysisResponse result = service.create(ownerId, request.title(), request.sourceText());
        URI location = URI.create("/api/v1/project-analyses/" + result.id());
        return ResponseEntity.created(location).body(result);
    }

    @GetMapping("/{id}")
    public ProjectAnalysisResponse get(
            @CurrentAccountId Long ownerId, @PathVariable("id") UUID id
    ) {
        return service.get(ownerId, id);
    }

    @PutMapping("/{id}/confirmation")
    public ProjectAnalysisResponse confirm(
            @CurrentAccountId Long ownerId, @PathVariable("id") UUID id,
            @Valid @RequestBody ConfirmRequest request
    ) {
        return service.confirm(ownerId, id, request.expectedVersion(), request.confirmedLines());
    }

    @GetMapping("/{id}/introduction")
    public IntroductionResponse introduction(
            @CurrentAccountId Long ownerId, @PathVariable("id") UUID id
    ) {
        return new IntroductionResponse(service.introduction(ownerId, id));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleVersionConflict() {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "项目解析记录已更新，请重新加载后再确认。"
        );
        problem.setProperty("code", "PROJECT_ANALYSIS_VERSION_CONFLICT");
        return problem;
    }

    public record CreateRequest(
            @NotBlank @Size(max = 120) String title,
            @NotBlank @Size(max = 15_000) String sourceText
    ) {
    }

    public record ConfirmRequest(
            @NotNull @PositiveOrZero Long expectedVersion,
            @NotEmpty Set<@NotNull @Positive Integer> confirmedLines
    ) {
    }

    public record IntroductionResponse(String text) {
    }
}
