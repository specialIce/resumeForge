package com.resumeforge.platform.careerprofile.api;

import com.resumeforge.platform.account.security.CurrentAccountId;
import com.resumeforge.platform.careerprofile.application.CareerProfileService;
import com.resumeforge.platform.resume.api.response.ResumeDraftResponse;
import jakarta.validation.Valid;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/career-profile")
public class CareerProfileController {

    private final CareerProfileService service;

    public CareerProfileController(CareerProfileService service) {
        this.service = service;
    }

    @GetMapping
    public CareerProfileResponse get(@CurrentAccountId Long ownerId) {
        return service.get(ownerId);
    }

    @PutMapping
    public CareerProfileResponse save(
            @CurrentAccountId Long ownerId,
            @Valid @RequestBody SaveCareerProfileRequest request
    ) {
        return service.save(ownerId, request.expectedVersion(), request.content());
    }

    @GetMapping("/draft")
    public ResumeDraftResponse draft(@CurrentAccountId Long ownerId) {
        return service.draft(ownerId);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleVersionConflict() {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "职业档案已变更，请重新加载后再保存。"
        );
        problem.setProperty("code", "CAREER_PROFILE_VERSION_CONFLICT");
        return problem;
    }
}
