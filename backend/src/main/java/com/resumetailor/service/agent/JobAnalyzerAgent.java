package com.resumetailor.service.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumetailor.domain.dto.response.JobAnalysis;
import com.resumetailor.domain.enums.AgentType;
import com.resumetailor.repository.PromptTemplateRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class JobAnalyzerAgent extends AbstractAiAgent<AgentContext, JobAnalysis> {

    private final ObjectMapper objectMapper;

    public JobAnalyzerAgent(ChatModel chatModel,
                            PromptTemplateRepository promptTemplateRepository,
                            ObjectMapper objectMapper) {
        super(chatModel, promptTemplateRepository);
        this.objectMapper = objectMapper;
    }

    @Override
    public JobAnalysis execute(AgentContext context) {
        log.info("Running JobAnalyzerAgent");
        String userPrompt = """
                Analyze this job description and extract structured information.

                Job Title: %s
                Company: %s

                Job Description:
                %s

                Return ONLY valid JSON matching this structure:
                {
                  "jobTitle": "string",
                  "company": "string",
                  "seniorityLevel": "string (Junior/Mid/Senior/Lead/Principal/Staff)",
                  "requiredSkills": ["skill1", "skill2"],
                  "preferredSkills": ["skill1", "skill2"],
                  "keyResponsibilities": ["resp1", "resp2"],
                  "requiredExperience": ["exp1", "exp2"],
                  "industryDomain": "string"
                }
                """.formatted(
                context.getJobTitle() != null ? context.getJobTitle() : "Not specified",
                context.getCompanyName() != null ? context.getCompanyName() : "Not specified",
                context.getJobDescription()
        );

        try {
            String response = callAi(getSystemPrompt(), userPrompt);
            String cleaned = extractJson(response);
            return objectMapper.readValue(cleaned, JobAnalysis.class);
        } catch (Exception e) {
            log.error("JobAnalyzerAgent failed, returning partial result", e);
            return JobAnalysis.builder()
                    .jobTitle(context.getJobTitle())
                    .company(context.getCompanyName())
                    .requiredSkills(List.of())
                    .preferredSkills(List.of())
                    .keyResponsibilities(List.of())
                    .requiredExperience(List.of())
                    .build();
        }
    }

    @Override
    public AgentType getAgentType() {
        return AgentType.JOB_ANALYZER;
    }

    @Override
    protected String getDefaultSystemPrompt() {
        return """
                You are an expert job description analyst. Your task is to extract structured information
                from job descriptions with high accuracy. Always return valid JSON only, no markdown, no explanation.
                Focus on technical skills, required qualifications, and key responsibilities.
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
