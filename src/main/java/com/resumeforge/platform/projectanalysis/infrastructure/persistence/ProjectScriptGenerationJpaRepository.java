package com.resumeforge.platform.projectanalysis.infrastructure.persistence;

import com.resumeforge.platform.projectanalysis.domain.ProjectScriptGeneration;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProjectScriptGenerationJpaRepository
        extends JpaRepository<ProjectScriptGeneration, String> {

    Page<ProjectScriptGeneration> findAllByAnalysisIdOrderByCreatedAtDescIdDesc(
            String analysisId,
            Pageable pageable
    );

    Optional<ProjectScriptGeneration> findByIdAndAnalysisId(
            String id,
            String analysisId
    );
}
