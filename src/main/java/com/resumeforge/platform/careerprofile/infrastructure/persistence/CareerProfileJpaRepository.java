package com.resumeforge.platform.careerprofile.infrastructure.persistence;

import com.resumeforge.platform.careerprofile.domain.CareerProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CareerProfileJpaRepository extends JpaRepository<CareerProfile, Long> {
}
