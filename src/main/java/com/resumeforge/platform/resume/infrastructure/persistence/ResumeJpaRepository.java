package com.resumeforge.platform.resume.infrastructure.persistence;

import com.resumeforge.platform.resume.domain.Resume;
import com.resumeforge.platform.resume.domain.ResumeStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface ResumeJpaRepository
        extends JpaRepository<Resume, Long> {

    Optional<Resume> findByPublicIdAndOwnerIdAndDeletedAtIsNull(
            String publicId,
            Long ownerId
    );

    Page<Resume> findAllByOwnerIdAndDeletedAtIsNull(
            Long ownerId,
            Pageable pageable
    );

    boolean existsByOwnerIdAndDefaultResumeTrueAndDeletedAtIsNull(
            Long ownerId
    );

//    Optional<Resume> findFirstByOwnerIdAndDeletedAtIsNullOrderByUpdatedAtDesc(
//            Long ownerId
//    );

    Optional<Resume>
    findFirstByOwnerIdAndStatusNotAndDeletedAtIsNullOrderByUpdatedAtDesc(
            Long ownerId,
            ResumeStatus excludedStatus
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select resume
        from Resume resume
        where resume.publicId = :publicId
          and resume.ownerId = :ownerId
          and resume.deletedAt is null
        """)
    Optional<Resume> findByOwnerIdAndPublicIdForUpdate(
            @Param("ownerId") Long ownerId,
            @Param("publicId") String publicId
    );

    @Modifying(flushAutomatically = true)
    @Query("""
        update Resume r
        set r.defaultResume=false, 
            r.lockVersion=r.lockVersion+1,
            r.updatedAt=:updatedAt
        where r.ownerId=:ownerId
          and r.defaultResume=true
          and r.deletedAt is null 
        """)
    int clearDefaultResumeForOwner(
            @Param("ownerId") Long ownerId,
            @Param("updatedAt")Instant updatedAt
    );


}