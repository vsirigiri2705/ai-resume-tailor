package com.resumetailor.service.agent;

import com.resumetailor.domain.dto.response.JobAnalysis;
import com.resumetailor.domain.enums.AgentType;
import com.resumetailor.repository.PromptTemplateRepository;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ResumeRewriterAgent extends AbstractAiAgent<ResumeRewriterAgent.RewriteInput, String> {

    public ResumeRewriterAgent(ChatModel chatModel, PromptTemplateRepository promptTemplateRepository) {
        super(chatModel, promptTemplateRepository);
    }

    @Data
    @Builder
    public static class RewriteInput {
        private AgentContext context;
        private JobAnalysis jobAnalysis;
    }

    @Override
    public String execute(RewriteInput input) {
        log.info("Running ResumeRewriterAgent");
        AgentContext ctx = input.getContext();
        JobAnalysis analysis = input.getJobAnalysis();

        String requiredSkills = analysis != null && analysis.getRequiredSkills() != null
                ? String.join(", ", analysis.getRequiredSkills()) : "not available";
        String preferredSkills = analysis != null && analysis.getPreferredSkills() != null
                ? String.join(", ", analysis.getPreferredSkills()) : "not available";

        String userPrompt = """
                Rewrite and optimize the following resume for ATS compatibility and job fit.

                TARGET ROLE: %s at %s
                SENIORITY LEVEL: %s

                REQUIRED SKILLS TO INCORPORATE: %s
                PREFERRED SKILLS TO INCORPORATE: %s

                CUSTOM INSTRUCTIONS FROM CANDIDATE: %s

                ORIGINAL RESUME:
                %s

                TARGET JOB DESCRIPTION:
                %s

                Instructions:
                1. Maintain all factual information — do NOT fabricate experience or skills
                2. Rewrite bullet points to use strong action verbs and quantifiable impact
                3. Naturally incorporate required keywords from the job description
                4. Optimize the summary/objective for the target role
                5. Reorder sections to highlight most relevant experience first
                6. Remove irrelevant content that doesn't serve this application
                7. Use ATS-friendly formatting (no tables, no columns, no special characters)
                8. Ensure consistent date formatting and professional tone

                Return the complete optimized resume in plain text format.
                """.formatted(
                analysis != null ? analysis.getJobTitle() : ctx.getJobTitle(),
                analysis != null ? analysis.getCompany() : ctx.getCompanyName(),
                analysis != null ? analysis.getSeniorityLevel() : "Senior",
                requiredSkills,
                preferredSkills,
                ctx.getCustomPrompt() != null ? ctx.getCustomPrompt() : "None provided",
                ctx.getRawResumeText(),
                ctx.getJobDescription()
        );

        return callAi(getSystemPrompt(), userPrompt);
    }

    @Override
    public AgentType getAgentType() {
        return AgentType.REWRITER;
    }

    @Override
    protected String getDefaultSystemPrompt() {
        return """
                You are an expert resume writer with 15+ years of experience helping candidates land
                roles at top tech companies, financial institutions, and Fortune 500 companies.
                You understand ATS systems deeply and know exactly how to optimize resumes for both
                machine scanning and human review. You never fabricate information — you only
                enhance and reframe what the candidate has actually done.
                """;
    }
}
