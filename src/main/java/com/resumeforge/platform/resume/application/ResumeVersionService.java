package com.resumeforge.platform.resume.application;

import com.resumeforge.platform.resume.api.response.ResumeEditorContentResponse;
import com.resumeforge.platform.resume.api.response.ResumeVersionResponse;
import com.resumeforge.platform.resume.api.response.ResumeVersionSummaryResponse;
import com.resumeforge.platform.resume.application.exception.ResumeNotFoundException;
import com.resumeforge.platform.resume.application.exception.ResumeVersionConflictException;
import com.resumeforge.platform.resume.application.exception.ResumeVersionNotFoundException;
import com.resumeforge.platform.resume.domain.Resume;
import com.resumeforge.platform.resume.domain.ResumeVersion;
import com.resumeforge.platform.resume.infrastructure.persistence.ResumeJpaRepository;
import com.resumeforge.platform.resume.infrastructure.persistence.ResumeVersionJpaRepository;
import com.resumeforge.platform.shared.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.resumeforge.platform.resume.api.response.ResumeVersionWriteResponse;


import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ResumeVersionService {
    private final ResumeVersionJpaRepository versionJpaRepository;
    private final ResumeJpaRepository jpaRepository;
    private final JsonMapper jsonMapper;

    public ResumeVersionService(
            ResumeVersionJpaRepository jR1,
            ResumeJpaRepository jR2,
            JsonMapper jsonMapper
    ){
        this.versionJpaRepository=jR1;
        this.jpaRepository=jR2;
        this.jsonMapper = jsonMapper;
    }

    @Transactional
    public ResumeVersionWriteResponse create(
            Long ownerId,
            UUID resumePublicId,
            JsonNode content,
            String changeSummary,
            long expectedLockVersion
    ) {
        Resume resume = jpaRepository.findByOwnerIdAndPublicIdForUpdate(
                ownerId, resumePublicId.toString()
        ).orElseThrow(ResumeNotFoundException::new);

        if (resume.getLockVersion() != expectedLockVersion) {
            throw new ResumeVersionConflictException();
        }

        int nextVersionNumber = versionJpaRepository
                .findMaxVersionNumberByResumeId(resume.getId()) + 1;

        ResumeVersion version = ResumeVersion.create(
                resume.getId(), nextVersionNumber, content, changeSummary
        );

        return saveVersion(resume, version);
    }

    public PageResponse<ResumeVersionSummaryResponse> findAll(
            Long ownerId,
            UUID publicId,
            int page,
            int size
    ){
        Resume resume = getOwnedResume(ownerId,publicId);

        PageRequest request = PageRequest.of(page, size);

        Page<ResumeVersionSummaryResponse> map = versionJpaRepository
                .findAllByResumeIdOrderByVersionNumberDesc(resume.getId(), request)
                .map(ResumeVersionSummaryResponse::from);

        return PageResponse.from(map);
    }


    public ResumeVersionResponse findOne(
            Long ownerId,
            UUID publicId,
            int versionNumber
    ) {
        // 1. 同样先验证父简历权限
        Resume resume = getOwnedResume(ownerId, publicId);
        // 2. 调用现有 findByResumeIdAndVersionNumber
        ResumeVersion resumeVersion = versionJpaRepository
                .findByResumeIdAndVersionNumber(
                        resume.getId(),
                        versionNumber
                ).orElseThrow(ResumeVersionNotFoundException::new);
        // 3. 找不到版本抛出 ResumeVersionNotFoundException
        return ResumeVersionResponse.from(resumeVersion,jsonMapper);
    }

    @Transactional
    public ResumeVersionWriteResponse restore(
            Long ownerId,
            UUID publicId,
            int sourceVersionNumber,
            long expectedLockVersion
    ) {
        Resume resume = jpaRepository.findByOwnerIdAndPublicIdForUpdate(
                ownerId, publicId.toString()
        ).orElseThrow(ResumeNotFoundException::new);

        if (resume.getLockVersion() != expectedLockVersion) {
            throw new ResumeVersionConflictException();
        }

        ResumeVersion source = versionJpaRepository
                .findByResumeIdAndVersionNumber(resume.getId(), sourceVersionNumber)
                .orElseThrow(ResumeVersionNotFoundException::new);

        int nextVersionNumber = versionJpaRepository
                .findMaxVersionNumberByResumeId(resume.getId()) + 1;

        ResumeVersion restored = ResumeVersion.create(
                resume.getId(),
                nextVersionNumber,
                jsonMapper.readTree(source.getContent()),
                "恢复自版本 " + sourceVersionNumber
        );

        return saveVersion(resume, restored);
    }

    private ResumeVersionWriteResponse saveVersion(Resume resume, ResumeVersion version) {
        resume.markEdited();
        ResumeVersion saved = versionJpaRepository.save(version);
        versionJpaRepository.flush();

        return ResumeVersionWriteResponse.from(
                ResumeVersionResponse.from(saved, jsonMapper),
                resume.getLockVersion()
        );
    }

    public ResumeEditorContentResponse findCurrentContent(
            Long ownerId,
            UUID publicId
    ) {
        Resume resume = getOwnedResume(ownerId, publicId);

        return versionJpaRepository
                .findFirstByResumeIdOrderByVersionNumberDesc(resume.getId())
                .map(version -> new ResumeEditorContentResponse(
                        resume.getPublicId(),
                        resume.getLockVersion(),
                        version.getVersionNumber(),
                        jsonMapper.readTree(version.getContent())
                ))
                .orElseGet(() -> new ResumeEditorContentResponse(
                        resume.getPublicId(),
                        resume.getLockVersion(),
                        0,
                        jsonMapper.createObjectNode()
                ));
    }




    private Resume getOwnedResume(
            Long ownerId,
            UUID resumePublicId
    ) {
        return jpaRepository
                .findByPublicIdAndOwnerIdAndDeletedAtIsNull(
                        resumePublicId.toString(),
                        ownerId
                )
                .orElseThrow(ResumeNotFoundException::new);
    }
}
