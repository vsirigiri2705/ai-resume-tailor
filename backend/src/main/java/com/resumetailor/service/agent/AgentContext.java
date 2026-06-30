package com.resumetailor.service.agent;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AgentContext {
    private String rawResumeText;
    private String jobDescription;
    private String jobTitle;
    private String companyName;
    private String customPrompt;
}
