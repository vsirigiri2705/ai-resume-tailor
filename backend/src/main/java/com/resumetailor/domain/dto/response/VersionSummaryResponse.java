package com.resumetailor.domain.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class VersionSummaryResponse {
    private UUID id;
    private Integer versionNumber;
    private Integer atsScore;
    private Integer matchScore;
    private LocalDateTime createdAt;
}
