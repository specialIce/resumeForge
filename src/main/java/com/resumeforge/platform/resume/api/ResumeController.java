package com.resumeforge.platform.resume.api;

import com.resumeforge.platform.resume.api.request.CreateResumeRequest;
import com.resumeforge.platform.resume.api.request.RenameResumeRequest;
import com.resumeforge.platform.resume.api.response.ResumeResponse;
import com.resumeforge.platform.resume.application.ResumeService;
import com.resumeforge.platform.shared.response.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.resumeforge.platform.account.security.CurrentAccountId;


import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resumes")
public class ResumeController {
    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService){
        this.resumeService=resumeService;
    }

    @PostMapping
    public ResponseEntity<ResumeResponse> create(
            @CurrentAccountId Long ownerId,
            @Valid @RequestBody CreateResumeRequest request
    ) {
        ResumeResponse response = resumeService.create(ownerId, request);
        URI location = URI.create("/api/v1/resumes/" + response.publicId());
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public PageResponse<ResumeResponse> findAll(
            @CurrentAccountId Long ownerId,

            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "页码不能小于0")
            int page,

            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "每页数量不能小于1")
            @Max(value = 100, message = "每页数量不能超过100")
            int size
    ){
        return resumeService.findAll(ownerId,page,size);
    }

    @GetMapping("/{publicId}")
    public ResumeResponse findByPublicId(
            @CurrentAccountId Long ownerId,

            @PathVariable
            UUID publicId
    ){
        return resumeService.findByPublicId(ownerId,publicId);
    }

    @PatchMapping("/{publicId}")//负责对资源的局部更新
    public ResumeResponse rename(
            @CurrentAccountId Long ownerId,

            @PathVariable
            UUID publicId,

            @Valid
            @RequestBody
            RenameResumeRequest request
    ){
        return resumeService.rename(ownerId, publicId, request);
    }

    @PostMapping("/{publicId}/copy")
    public ResponseEntity<ResumeResponse> copy(
            @CurrentAccountId Long ownerId,

            @PathVariable
            UUID publicId
    ){
        ResumeResponse response = resumeService.copy(ownerId, publicId);
        URI location = URI.create("/api/v1/resumes/");

        return ResponseEntity
                .created(location)
                .body(response);
    }

    @PutMapping("/{publicId}/default")
    public ResumeResponse setDefault(
            @CurrentAccountId Long ownerId,

            @PathVariable
            UUID publicId
    ){
        return resumeService.setDefault(ownerId,publicId);
    }

    @DeleteMapping("/{publicId}")
    public ResponseEntity<Void> softDelete(
            @CurrentAccountId Long ownerId,

            @PathVariable
            UUID publicId,

            @RequestParam
            @PositiveOrZero
            Long version
    ){
        resumeService.softDelete(
                ownerId,
                publicId,
                version.longValue()
        );
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{publicId}/archive")
    public ResumeResponse archive(
            @CurrentAccountId Long ownerId,

            @PathVariable
            UUID publicId,

            @RequestParam
            @PositiveOrZero
            Long version
    ){
        return resumeService
                .archive(
                        ownerId,
                        publicId,
                        version.longValue()
                );
    }

    @PutMapping("/{publicId}/activate")
    public ResumeResponse activate(
            @CurrentAccountId Long ownerId,

            @PathVariable
            UUID publicId,

            @RequestParam
            @PositiveOrZero
            Long version
    ) {
        return resumeService
                .activate(
                        ownerId,
                        publicId,
                        version.longValue()
                );
    }

}
