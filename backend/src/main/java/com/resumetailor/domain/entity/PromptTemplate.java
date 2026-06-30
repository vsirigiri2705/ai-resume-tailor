package com.resumetailor.domain.entity;

import com.resumetailor.domain.enums.AgentType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "prompt_templates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PromptTemplate extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "agent_type", nullable = false)
    private AgentType agentType;

    @Column(name = "template_content", nullable = false, columnDefinition = "TEXT")
    private String templateContent;

    @Column(name = "version", length = 20)
    private String version;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private Boolean active = true;
}
