package com.resumeforge.platform.interview.infrastructure.persistence;

import com.resumeforge.platform.interview.domain.InterviewSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InterviewSessionJpaRepository
        extends JpaRepository<InterviewSession, String> {
    List<InterviewSession> findTop20ByOwnerIdOrderByUpdatedAtDescIdDesc(Long ownerId);

    Optional<InterviewSession> findByIdAndOwnerId(String id, Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select session
            from InterviewSession session
            where session.id = :id and session.ownerId = :ownerId
            """)
    Optional<InterviewSession> findOwnedForUpdate(
            @Param("id") String id,
            @Param("ownerId") Long ownerId
    );
}
