package com.resumetailor.domain.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class JobAnalysis {
    private String jobTitle;
    private String company;
    private String seniorityLevel;
    private List<String> requiredSkills;
    private List<String> preferredSkills;
    private List<String> keyResponsibilities;
    private List<String> requiredExperience;
    private String industryDomain;
}
