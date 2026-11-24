package com.resumeforge.platform.resume.application;

import com.resumeforge.platform.resume.api.request.CreateResumeRequest;
import com.resumeforge.platform.resume.api.response.ResumeResponse;
import com.resumeforge.platform.resume.domain.Resume;
import com.resumeforge.platform.resume.domain.ResumeStatus;
import com.resumeforge.platform.resume.infrastructure.persistence.ResumeJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ResumeServiceTest {
    @Mock
    private ResumeJpaRepository resumeRepository;

    @InjectMocks
    private ResumeService resumeService;

    @Test
    @DisplayName("创建用户第一份简历时应自动设为默认")
    void create_firstResume_shouldBeDefault(){
        Long ownerId=1L;
        CreateResumeRequest request = new CreateResumeRequest("Java后端开发简历");

        when(resumeRepository
                .existsByOwnerIdAndDefaultResumeTrueAndDeletedAtIsNull(ownerId))
                .thenReturn(false);

        when(resumeRepository.save(any(Resume.class)))
                .thenAnswer(invocation->
                        invocation.getArgument(0,Resume.class));

        ResumeResponse result = resumeService.create(ownerId, request);

        assertThat(result.title()).isEqualTo("Java后端开发简历");
        assertThat(result.defaultResume()).isTrue();
        assertThat(result.status()).isEqualTo(ResumeStatus.DRAFT);
        assertThat(result.publicId()).isNotNull();

        verify(resumeRepository)
                .existsByOwnerIdAndDefaultResumeTrueAndDeletedAtIsNull(ownerId);
        verify(resumeRepository)
                .save(any(Resume.class));

    }

    @Test
    @DisplayName("已有默认简历时新创建的简历不应成为默认简历")
    void create_whenDefaultAlreadyExists_shouldNotBeDefault(){
        Long ownerId=1L;
        CreateResumeRequest request = new CreateResumeRequest("第二份简历");

        when(resumeRepository
                .existsByOwnerIdAndDefaultResumeTrueAndDeletedAtIsNull(ownerId))
                .thenReturn(true);

        when(resumeRepository.save(any(Resume.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0,Resume.class));

        ResumeResponse result=
                resumeService.create(ownerId,request);

        assertThat(result.title()).isEqualTo("第二份简历");
        assertThat(result.defaultResume()).isFalse();
        assertThat(result.status()).isEqualTo(ResumeStatus.DRAFT);
        verify(resumeRepository).save(any(Resume.class));
    }

    @Test
    @DisplayName("归档默认简历后应选择最近的非归档简历作为默认")
    void archive_defaultResume_shouldAssignEligibleResumeAsDefault(){
        Long ownerId=1L;
        Resume currentDefault=Resume.create(
                ownerId,
                "当前默认简历"
        );
        currentDefault.markAsDefault();
        Resume candidate=Resume.create(
                ownerId,
                "候选默认简历"
        );
        UUID publicId=UUID.fromString(
                currentDefault.getPublicId()
        );

        when(
                resumeRepository
                        .findByPublicIdAndOwnerIdAndDeletedAtIsNull(
                                publicId.toString(),
                                ownerId
                        )
        ).thenReturn(Optional.of(currentDefault));

        when(resumeRepository
                .findFirstByOwnerIdAndStatusNotAndDeletedAtIsNullOrderByUpdatedAtDesc(
                        ownerId,
                        ResumeStatus.ARCHIVED
                )
        ).thenReturn(Optional.of(candidate));

        ResumeResponse result = resumeService.archive(ownerId, publicId, 0L);

        assertThat(result.status()).isEqualTo(ResumeStatus.ARCHIVED);
        assertThat(result.defaultResume()).isFalse();
        assertThat(candidate.isDefaultResume()).isTrue();

        verify(resumeRepository)
                .findFirstByOwnerIdAndStatusNotAndDeletedAtIsNullOrderByUpdatedAtDesc(
                        ownerId,
                        ResumeStatus.ARCHIVED
                );
    }
}
