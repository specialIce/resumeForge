package com.resumeforge.platform.resume.api;

import com.resumeforge.platform.account.security.CurrentAccountId;
import com.resumeforge.platform.resume.api.request.CreateResumeFromProfileRequest;
import com.resumeforge.platform.resume.api.response.ResumeEditorContentResponse;
import com.resumeforge.platform.resume.application.ResumeFromProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/resumes")
public class ResumeFromProfileController {

    private final ResumeFromProfileService service;

    public ResumeFromProfileController(ResumeFromProfileService service) {
        this.service = service;
    }

    @PostMapping("/from-career-profile")
    public ResponseEntity<ResumeEditorContentResponse> create(
            @CurrentAccountId Long ownerId,
            @Valid @RequestBody CreateResumeFromProfileRequest request
    ) {
        ResumeEditorContentResponse result = service.create(
                ownerId, request.title(), request.expectedProfileVersion()
        );

        URI location = URI.create("/api/v1/resumes/" + result.publicId());
        return ResponseEntity.created(location).body(result);
    }
}
