package com.resumeforge.platform.resume.api;

import com.resumeforge.platform.resume.api.request.ReviewResumeRequest;
import com.resumeforge.platform.resume.api.response.ResumeReviewResponse;
import com.resumeforge.platform.resume.review.ResumeReviewService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ResumeReviewController {

    private final ResumeReviewService reviewService;

    public ResumeReviewController(ResumeReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/api/v1/resume-review")
    public ResumeReviewResponse review(@Valid @RequestBody ReviewResumeRequest request) {
        return reviewService.review(request.content());
    }
}