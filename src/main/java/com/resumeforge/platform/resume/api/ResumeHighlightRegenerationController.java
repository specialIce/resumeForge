package com.resumeforge.platform.resume.api;

import com.resumeforge.platform.account.security.CurrentAccountId;
import com.resumeforge.platform.resume.api.request.RegenerateResumeHighlightsRequest;
import com.resumeforge.platform.resume.application.ResumeHighlightRegenerationService;
import com.resumeforge.platform.resume.application.ResumeHighlightRegenerationService.HighlightPreview;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resumes")
public class ResumeHighlightRegenerationController {

    private final ResumeHighlightRegenerationService service;

    public ResumeHighlightRegenerationController(
            ResumeHighlightRegenerationService service
    ) {
        this.service = service;
    }

    @PostMapping("/{publicId}/regenerate-highlights")
    public HighlightPreview regenerate(
            @CurrentAccountId Long ownerId,
            @PathVariable("publicId") UUID publicId,
            @Valid @RequestBody RegenerateResumeHighlightsRequest request
    ) {
        return service.preview(ownerId, publicId, request);
    }
}
