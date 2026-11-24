package com.resumeforge.platform.resume.application;

import com.resumeforge.platform.resume.api.request.CreateResumeRequest;
import com.resumeforge.platform.resume.api.request.RenameResumeRequest;
import com.resumeforge.platform.resume.api.response.ResumeResponse;
import com.resumeforge.platform.resume.application.exception.ResumeNotFoundException;
import com.resumeforge.platform.resume.application.exception.ResumeStateConflictException;
import com.resumeforge.platform.resume.application.exception.ResumeVersionConflictException;
import com.resumeforge.platform.resume.domain.Resume;
import com.resumeforge.platform.resume.domain.ResumeStatus;
import com.resumeforge.platform.resume.infrastructure.persistence.ResumeJpaRepository;
import com.resumeforge.platform.shared.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.print.Pageable;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ResumeService {
    private final ResumeJpaRepository resumeJpaRepository;

    public ResumeService(ResumeJpaRepository resumeJpaRepository){
        this.resumeJpaRepository=resumeJpaRepository;
    }

    @Transactional
    public ResumeResponse create(Long ownerId, CreateResumeRequest request){
        Resume resume = Resume.create(ownerId, request.title());

        markAsDefaultWhenNecessary(
                ownerId,
                resume
        );

        Resume save = resumeJpaRepository.save(resume);

        return ResumeResponse.from(save);
    }

    public PageResponse<ResumeResponse> findAll(
            Long ownerId,
            int page,
            int size
    ){
        PageRequest Pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "updatedAt"));

        Page<Resume> find =
                resumeJpaRepository
                        .findAllByOwnerIdAndDeletedAtIsNull(
                                ownerId,
                                Pageable
                        );

        Page<ResumeResponse> map = find.map(ResumeResponse::from);
        return PageResponse.from(map);

    }

    @Transactional
    public  ResumeResponse findByPublicId(
            Long ownerId,
            UUID publicId
    ){
        Resume resume = getOwnedResume(ownerId,publicId);

        return ResumeResponse.from(resume);
    }

    //改名服务（检查版本）
    @Transactional//修改部分数据
    public ResumeResponse rename(Long ownerId, UUID publicId, RenameResumeRequest request){
        Resume resume = getOwnedResume(ownerId, publicId);
        ensureExpectedVersion(resume, request.version());
        resume.rename(request.title());
        resumeJpaRepository.flush();
        return ResumeResponse.from(resume);
    }



    //复制简历
    @Transactional
    public ResumeResponse copy(
            Long ownerId,
            UUID publicId
    ){
        Resume resume = getOwnedResume(ownerId, publicId);
        Resume copiedResume = resume.copyAsNew();
        markAsDefaultWhenNecessary(ownerId,copiedResume);
        Resume save = resumeJpaRepository.save(copiedResume);

        return ResumeResponse.from(save);

    }

    //设置默认简历
    @Transactional
    public ResumeResponse setDefault(
            Long ownerId,
            UUID publicId
    ){
        Resume targetResume = getOwnedResume(ownerId, publicId);

        if (targetResume.getStatus()
                == ResumeStatus.ARCHIVED) {
            throw new ResumeStateConflictException(
                    "归档简历不能设置为默认简历"
            );
        }

        if(targetResume.isDefaultResume())
            return ResumeResponse.from(targetResume);

        resumeJpaRepository.clearDefaultResumeForOwner(
                ownerId,
                Instant.now()
        );

        targetResume.markAsDefault();
        resumeJpaRepository.flush();
        return  ResumeResponse.from(targetResume);
    }


    @Transactional
    public void softDelete(
            Long ownerId,
            UUID publicId,
            long expectedVersion
    ) {
        Resume resume = getOwnedResume(ownerId, publicId);

        ensureExpectedVersion(resume,expectedVersion);

        boolean isDefaultResume = resume.isDefaultResume();
        resume.softDelete();
        resumeJpaRepository.flush();

        if (isDefaultResume){
            assignMostRecentEligibleDefault(ownerId);

            resumeJpaRepository.flush();
        }
    }

    @Transactional
    public ResumeResponse archive(
            Long ownerId,
            UUID publicId,
            long expectedVersion
    ){
        Resume resume = getOwnedResume(ownerId, publicId);
        if(resume.getStatus()== ResumeStatus.ARCHIVED)
            return ResumeResponse.from(resume);

        ensureExpectedVersion(resume,expectedVersion);
        boolean wasDefaultResume = resume.isDefaultResume();

        resume.archive();
        resumeJpaRepository.flush();

        if(wasDefaultResume){
            assignMostRecentEligibleDefault(ownerId);
            resumeJpaRepository.flush();
        }

        return ResumeResponse.from(resume);
    }

    @Transactional
    public ResumeResponse activate(
            Long ownerId,
            UUID publicId,
            long expectedVersion
    ){
        Resume resume = getOwnedResume(ownerId, publicId);
        if(resume.getStatus()==ResumeStatus.ACTIVE)
            return ResumeResponse.from(resume);

        ensureExpectedVersion(resume,expectedVersion);

        resume.activate();

        markAsDefaultWhenNecessary(ownerId,resume);
        resumeJpaRepository.flush();

        return ResumeResponse.from(resume);

    }













    //辅助函数，当需要时标注为默认
    private void markAsDefaultWhenNecessary(
            Long ownerId,
            Resume resume
    ){
        boolean hasDefaultResume = resumeJpaRepository
                .existsByOwnerIdAndDefaultResumeTrueAndDeletedAtIsNull(ownerId);

        if(!hasDefaultResume)resume.markAsDefault();
    }

    //辅助函数，根据ownerId和publicId快捷获取Resume
    private Resume getOwnedResume(
            Long ownerId,
            UUID publicId
    ) {
        return resumeJpaRepository
                .findByPublicIdAndOwnerIdAndDeletedAtIsNull(publicId.toString(), ownerId)
                .orElseThrow(ResumeNotFoundException::new);
    }

    //查找并设置最近更改的简历为默认简历
    private void assignMostRecentEligibleDefault(Long ownerId){
        resumeJpaRepository
                .findFirstByOwnerIdAndStatusNotAndDeletedAtIsNullOrderByUpdatedAtDesc(
                        ownerId,
                        ResumeStatus.ARCHIVED
                )
                .ifPresent(Resume::markAsDefault);
    }

    //确实是否为正确版本
    private void ensureExpectedVersion(
            Resume resume,
            long expectedVersion
    ){
        if(resume.getLockVersion()!=expectedVersion)
            throw new ResumeVersionConflictException();
    }

}
