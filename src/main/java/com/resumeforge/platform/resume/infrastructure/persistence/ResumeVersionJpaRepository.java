package com.resumeforge.platform.resume.infrastructure.persistence;

import com.resumeforge.platform.resume.domain.ResumeVersion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ResumeVersionJpaRepository extends JpaRepository<ResumeVersion,Long> {

    Page<ResumeVersion> findAllByResumeIdOrderByVersionNumberDesc(
            Long resumeId,
            Pageable pageable
    );

    Optional<ResumeVersion> findByResumeIdAndVersionNumber(
            Long resumeId,
            int versionNumber
    );

    Optional<ResumeVersion> findFirstByResumeIdOrderByVersionNumberDesc(
            Long resumeId
    );

    @Query("""
            select coalesce(max(version.versionNumber), 0)
            from ResumeVersion version
            where version.resumeId = :resumeId
            """)
    int findMaxVersionNumberByResumeId(
            @Param("resumeId") Long resumeId
    );
}
