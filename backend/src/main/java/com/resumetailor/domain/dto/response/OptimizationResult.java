package com.resumetailor.domain.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@Builder
public class OptimizationResult {
    private UUID sessionId;
    private UUID versionId;
    private Integer versionNumber;
    private String optimizedContent;
    private Integer atsScore;
    private Integer matchScore;
    private String reasoning;
    private List<String> missingSkills;
    private List<String> improvementSuggestions;
    private List<String> keywordsAdded;
    private JobAnalysis jobAnalysis;
}
