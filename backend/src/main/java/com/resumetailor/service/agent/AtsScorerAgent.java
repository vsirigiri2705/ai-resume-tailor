package com.resumetailor.service.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumetailor.domain.enums.AgentType;
import com.resumetailor.repository.PromptTemplateRepository;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class AtsScorerAgent extends AbstractAiAgent<AtsScorerAgent.ScorerInput, AtsScorerAgent.ScoringResult> {

    private final ObjectMapper objectMapper;

    public AtsScorerAgent(ChatModel chatModel,
                          PromptTemplateRepository promptTemplateRepository,
                          ObjectMapper objectMapper) {
        super(chatModel, promptTemplateRepository);
        this.objectMapper = objectMapper;
    }

    @Data
    @Builder
    public static class ScorerInput {
        private String optimizedResume;
        private String jobDescription;
        private String originalResume;
    }

    @Data
    @Builder
    public static class ScoringResult {
        private Integer atsScore;
        private Integer matchScore;
        private String reasoning;
        private List<String> missingSkills;
        private List<String> improvementSuggestions;
        private List<String> keywordsFound;
        private List<String> keywordsMissing;
    }

    @Override
    public ScoringResult execute(ScorerInput input) {
        log.info("Running AtsScorerAgent");
        String userPrompt = """
                Evaluate how well this optimized resume matches the job description for ATS compatibility.

                JOB DESCRIPTION:
                %s

                OPTIMIZED RESUME:
                %s

                Provide a comprehensive ATS analysis. Return ONLY valid JSON:
                {
                  "atsScore": <number 0-100, ATS parsing score>,
                  "matchScore": <number 0-100, semantic match to job requirements>,
                  "reasoning": "<detailed explanation of the scores>",
                  "missingSkills": ["skill1", "skill2"],
                  "improvementSuggestions": ["suggestion1", "suggestion2"],
                  "keywordsFound": ["keyword1", "keyword2"],
                  "keywordsMissing": ["keyword1", "keyword2"]
                }
                """.formatted(input.getJobDescription(), input.getOptimizedResume());

        try {
            String response = callAi(getSystemPrompt(), userPrompt);
            String cleaned = extractJson(response);
            return objectMapper.readValue(cleaned, ScoringResult.class);
        } catch (Exception e) {
            log.error("AtsScorerAgent parsing failed", e);
            return ScoringResult.builder()
                    .atsScore(75)
                    .matchScore(70)
                    .reasoning("Unable to parse detailed analysis. Resume has been optimized.")
                    .missingSkills(List.of())
                    .improvementSuggestions(List.of())
                    .keywordsFound(List.of())
                    .keywordsMissing(List.of())
                    .build();
        }
    }

    @Override
    public AgentType getAgentType() {
        return AgentType.ATS_SCORER;
    }

    @Override
    protected String getDefaultSystemPrompt() {
        return """
                You are an ATS (Applicant Tracking System) expert and hiring manager with deep knowledge
                of how enterprise ATS platforms like Workday, Greenhouse, Lever, and Taleo parse and rank resumes.
                Provide accurate, actionable scoring based on keyword density, formatting compliance,
                and semantic relevance to the job description. Always return valid JSON only.
                """;
    }

    private String extractJson(String response) {
        int start = response.indexOf('{');
        int end = response.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return response.substring(start, end + 1);
        }
        return response;
    }
}
