package com.resumeforge.platform.resume.api;

import com.resumeforge.platform.resume.api.request.CreateResumeVersionRequest;
import com.resumeforge.platform.resume.api.request.RestoreResumeVersionRequest;
import com.resumeforge.platform.resume.api.response.ResumeEditorContentResponse;
import com.resumeforge.platform.resume.api.response.ResumeVersionResponse;
import com.resumeforge.platform.resume.api.response.ResumeVersionSummaryResponse;
import com.resumeforge.platform.resume.api.response.ResumeVersionWriteResponse;
import com.resumeforge.platform.resume.application.ResumeVersionService;
import com.resumeforge.platform.shared.response.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.resumeforge.platform.account.security.CurrentAccountId;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resumes")
public class ResumeVersionController {
    private final ResumeVersionService resumeVersionService;

    public ResumeVersionController(
            ResumeVersionService resumeVersionService
    ){
        this.resumeVersionService=resumeVersionService;
    }

    @PostMapping("/{publicId}/versions")
    public ResponseEntity<ResumeVersionWriteResponse> create(
            @CurrentAccountId Long ownerId,
            @PathVariable UUID publicId,
            @Valid @RequestBody CreateResumeVersionRequest request
    ) {
        ResumeVersionWriteResponse response = resumeVersionService.create(
                ownerId, publicId, request.content(),
                request.changeSummary(), request.expectedLockVersion()
        );

        URI location = URI.create(
                "/api/v1/resumes/" + publicId + "/versions/" + response.versionNumber()
        );
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{publicId}/versions")
    public PageResponse<ResumeVersionSummaryResponse> findAll(
            @CurrentAccountId Long ownerId,

            @PathVariable
            UUID publicId,

            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "页码不能小于0")
            int page,

            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "每页数量不能小于1")
            @Max(value = 100, message = "每页数量不能超过100")
            int size
    ) {
        return resumeVersionService.findAll(ownerId, publicId, page, size);
    }

    @GetMapping("/{publicId}/versions/{versionNumber}")
    public ResumeVersionResponse findOne(
            @CurrentAccountId Long ownerId,

            @PathVariable
            UUID publicId,

            @PathVariable
            @Positive(message = "版本号必须大于0")
            int versionNumber
    ) {
        return resumeVersionService.findOne(
                ownerId,
                publicId,
                versionNumber
        );
    }

    @PostMapping("/{publicId}/versions/{versionNumber}/restore")
    public ResponseEntity<ResumeVersionWriteResponse> restore(
            @CurrentAccountId Long ownerId,
            @PathVariable UUID publicId,
            @PathVariable
            @Positive(message = "版本号必须大于0")
            int versionNumber,
            @Valid @RequestBody RestoreResumeVersionRequest request
    ) {
        ResumeVersionWriteResponse response = resumeVersionService.restore(
                ownerId, publicId, versionNumber, request.expectedLockVersion()
        );

        URI location = URI.create(
                "/api/v1/resumes/" + publicId + "/versions/" + response.versionNumber()
        );
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{publicId}/content")
    public ResumeEditorContentResponse findCurrentContent(
            @CurrentAccountId Long ownerId,

            @PathVariable
            UUID publicId
    ) {
        return resumeVersionService.findCurrentContent(ownerId, publicId);
    }

}
