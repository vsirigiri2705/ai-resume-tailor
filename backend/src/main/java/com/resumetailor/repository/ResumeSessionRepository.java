package com.resumetailor.repository;

import com.resumetailor.domain.entity.ResumeSession;
import com.resumetailor.domain.enums.ProcessingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ResumeSessionRepository extends JpaRepository<ResumeSession, UUID> {

    Page<ResumeSession> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<ResumeSession> findByStatusIn(List<ProcessingStatus> statuses);

    @Query("SELECT s FROM ResumeSession s LEFT JOIN FETCH s.versions WHERE s.id = :id")
    java.util.Optional<ResumeSession> findByIdWithVersions(UUID id);
}
