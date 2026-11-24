package com.resumeforge.platform.projectanalysis.api;

import com.resumeforge.platform.account.security.CurrentAccountId;
import com.resumeforge.platform.projectanalysis.application.ProjectInterviewScriptService;
import com.resumeforge.platform.shared.response.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/project-analyses")
public class ProjectInterviewScriptController {

    private final ProjectInterviewScriptService service;

    public ProjectInterviewScriptController(ProjectInterviewScriptService service) {
        this.service = service;
    }

    @PostMapping("/{id}/interview-script")
    public ProjectScriptResponse generate(
            @CurrentAccountId Long ownerId,
            @PathVariable("id") UUID id,
            @Valid @RequestBody ScriptRequest request
    ) {
        return service.generate(ownerId, id, request.targetRole());
    }

    @GetMapping("/{id}/interview-scripts")
    public PageResponse<ProjectScriptResponse> history(
            @CurrentAccountId Long ownerId,
            @PathVariable("id") UUID id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return service.history(ownerId, id, page, size);
    }

    @GetMapping("/{id}/interview-scripts/{generationId}")
    public ProjectScriptResponse findOne(
            @CurrentAccountId Long ownerId,
            @PathVariable("id") UUID id,
            @PathVariable("generationId") UUID generationId
    ) {
        return service.findOne(ownerId, id, generationId);
    }

    public record ScriptRequest(
            @NotBlank(message = "请填写目标岗位")
            @Size(max = 80, message = "目标岗位不能超过 80 个字符")
            String targetRole
    ) {
    }
}