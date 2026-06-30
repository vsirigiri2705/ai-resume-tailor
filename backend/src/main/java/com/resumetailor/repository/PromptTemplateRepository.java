package com.resumetailor.repository;

import com.resumetailor.domain.entity.PromptTemplate;
import com.resumetailor.domain.enums.AgentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PromptTemplateRepository extends JpaRepository<PromptTemplate, UUID> {

    Optional<PromptTemplate> findByAgentTypeAndActiveTrue(AgentType agentType);

    Optional<PromptTemplate> findByNameAndActiveTrue(String name);
}
