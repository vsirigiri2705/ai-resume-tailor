package com.resumetailor.domain.entity;

import com.resumetailor.domain.enums.AgentType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "agent_results")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentResult extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "version_id", nullable = false)
    private ResumeVersion version;

    @Enumerated(EnumType.STRING)
    @Column(name = "agent_type", nullable = false)
    private AgentType agentType;

    @Column(name = "input_data", columnDefinition = "TEXT")
    private String inputData;

    @Column(name = "output_data", columnDefinition = "TEXT")
    private String outputData;

    @Column(name = "execution_time_ms")
    private Long executionTimeMs;

    @Column(name = "success", nullable = false)
    private Boolean success;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
}
