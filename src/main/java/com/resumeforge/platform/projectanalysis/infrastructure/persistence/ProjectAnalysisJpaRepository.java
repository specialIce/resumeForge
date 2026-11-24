package com.resumeforge.platform.projectanalysis.infrastructure.persistence;

import com.resumeforge.platform.projectanalysis.domain.ProjectAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProjectAnalysisJpaRepository extends JpaRepository<ProjectAnalysis, String> {

    Optional<ProjectAnalysis> findByIdAndOwnerId(String id, Long ownerId);
}
