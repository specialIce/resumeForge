package com.resumeforge.platform.resume.application;

import com.resumeforge.platform.careerprofile.api.CareerProfileResponse;
import com.resumeforge.platform.careerprofile.application.CareerProfileService;
import com.resumeforge.platform.resume.api.request.CreateResumeRequest;
import com.resumeforge.platform.resume.api.response.ResumeEditorContentResponse;
import com.resumeforge.platform.resume.api.response.ResumeResponse;
import com.resumeforge.platform.resume.api.response.ResumeVersionWriteResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class ResumeFromProfileService {

    private final CareerProfileService careerProfileService;
    private final ResumeService resumeService;
    private final ResumeVersionService versionService;

    public ResumeFromProfileService(
            CareerProfileService careerProfileService,
            ResumeService resumeService,
            ResumeVersionService versionService
    ) {
        this.careerProfileService = careerProfileService;
        this.resumeService = resumeService;
        this.versionService = versionService;
    }

    @Transactional
    public ResumeEditorContentResponse create(
            Long ownerId, String title, long expectedProfileVersion
    ) {
        CareerProfileResponse profile = careerProfileService.get(ownerId);

        if (!profile.exists()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "请先保存职业档案。"
            );
        }
        if (profile.version() != expectedProfileVersion) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "职业档案已变更，请重新加载后再创建简历。"
            );
        }

        ResumeResponse resume = resumeService.create(ownerId, new CreateResumeRequest(title));
        ResumeVersionWriteResponse firstVersion = versionService.create(
                ownerId,
                UUID.fromString(resume.publicId()),
                profile.content(),
                "从职业档案创建",
                resume.version()
        );

        return new ResumeEditorContentResponse(
                resume.publicId(),
                firstVersion.lockVersion(),
                firstVersion.versionNumber(),
                firstVersion.content()
        );
    }
}
