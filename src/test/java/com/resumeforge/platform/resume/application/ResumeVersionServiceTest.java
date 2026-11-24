package com.resumeforge.platform.resume.application;

import com.resumeforge.platform.resume.application.exception.ResumeVersionConflictException;
import com.resumeforge.platform.resume.domain.Resume;
import com.resumeforge.platform.resume.domain.ResumeVersion;
import com.resumeforge.platform.resume.infrastructure.persistence.ResumeJpaRepository;
import com.resumeforge.platform.resume.infrastructure.persistence.ResumeVersionJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeVersionServiceTest {

    @Mock
    private ResumeVersionJpaRepository versionRepository;

    @Mock
    private ResumeJpaRepository resumeRepository;

    private ResumeVersionService service;
    private JsonMapper jsonMapper;

    @BeforeEach
    void setUp() {
        jsonMapper = new JsonMapper();
        service = new ResumeVersionService(
                versionRepository,
                resumeRepository,
                jsonMapper
        );
    }

    @Test
    void create_whenLockVersionIsStale_shouldNotSave() {
        Long ownerId = 2L;
        UUID publicId = UUID.randomUUID();
        Resume resume = mock(Resume.class);

        when(resumeRepository.findByOwnerIdAndPublicIdForUpdate(
                ownerId, publicId.toString()
        )).thenReturn(Optional.of(resume));
        when(resume.getLockVersion()).thenReturn(5L);

        JsonNode content = jsonMapper.readTree(
                "{\"basic\":{\"name\":\"测试用户\"}}"
        );

        assertThatThrownBy(() -> service.create(
                ownerId, publicId, content, "修改姓名", 4L
        )).isInstanceOf(ResumeVersionConflictException.class);

        verifyNoInteractions(versionRepository);
        verify(resume, never()).markEdited();
    }

    @Test
    void create_whenLockVersionMatches_shouldSaveNextVersion() {
        Long ownerId = 2L;
        UUID publicId = UUID.randomUUID();
        Resume resume = mock(Resume.class);

        when(resumeRepository.findByOwnerIdAndPublicIdForUpdate(
                ownerId, publicId.toString()
        )).thenReturn(Optional.of(resume));
        when(resume.getLockVersion()).thenReturn(5L);
        when(resume.getId()).thenReturn(7L);
        when(versionRepository.findMaxVersionNumberByResumeId(7L))
                .thenReturn(2);
        when(versionRepository.save(any(ResumeVersion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        JsonNode content = jsonMapper.readTree(
                "{\"basic\":{\"name\":\"测试用户\"}}"
        );

        var result = service.create(
                ownerId, publicId, content, "修改姓名", 5L
        );

        assertThat(result.versionNumber()).isEqualTo(3);
        assertThat(result.content().toString())
                .isEqualTo(content.toString());
        assertThat(result.changeSummary()).isEqualTo("修改姓名");

        verify(resume).markEdited();
        verify(versionRepository).flush();
    }
}
