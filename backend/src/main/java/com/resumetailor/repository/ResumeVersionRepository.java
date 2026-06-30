package com.resumetailor.repository;

import com.resumetailor.domain.entity.ResumeVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ResumeVersionRepository extends JpaRepository<ResumeVersion, UUID> {

    List<ResumeVersion> findBySessionIdOrderByVersionNumberDesc(UUID sessionId);

    @Query("SELECT MAX(v.versionNumber) FROM ResumeVersion v WHERE v.session.id = :sessionId")
    Optional<Integer> findMaxVersionNumberBySessionId(UUID sessionId);

    @Query("SELECT v FROM ResumeVersion v LEFT JOIN FETCH v.agentResults WHERE v.id = :id")
    Optional<ResumeVersion> findByIdWithAgentResults(UUID id);
}
