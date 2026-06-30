package com.resumetailor.service.impl;

import com.resumetailor.domain.dto.response.JobAnalysis;
import com.resumetailor.domain.dto.response.OptimizationResult;
import com.resumetailor.domain.entity.AgentResult;
import com.resumetailor.domain.entity.ResumeSession;
import com.resumetailor.domain.entity.ResumeVersion;
import com.resumetailor.domain.enums.AgentType;
import com.resumetailor.domain.enums.ProcessingStatus;
import com.resumetailor.exception.ResourceNotFoundException;
import com.resumetailor.repository.ResumeSessionRepository;
import com.resumetailor.repository.ResumeVersionRepository;
import com.resumetailor.service.PdfGenerationService;
import com.resumetailor.service.ResumeOrchestrationService;
import com.resumetailor.service.StorageService;
import com.resumetailor.service.agent.AgentContext;
import com.resumetailor.service.agent.AtsScorerAgent;
import com.resumetailor.service.agent.JobAnalyzerAgent;
import com.resumetailor.service.agent.ResumeRewriterAgent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeOrchestrationServiceImpl implements ResumeOrchestrationService {

    private final ResumeSessionRepository sessionRepository;
    private final ResumeVersionRepository versionRepository;
    private final JobAnalyzerAgent jobAnalyzerAgent;
    private final ResumeRewriterAgent rewriterAgent;
    private final AtsScorerAgent atsScorerAgent;
    private final PdfGenerationService pdfGenerationService;
    private final StorageService storageService;

    @Override
    @Transactional
    public OptimizationResult optimize(UUID sessionId) {
        ResumeSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));

        if (session.getRawResumeText() == null || session.getRawResumeText().isBlank()) {
            throw new IllegalStateException("No resume text available for session: " + sessionId);
        }

        session.setStatus(ProcessingStatus.ANALYZING);
        sessionRepository.save(session);

        AgentContext context = AgentContext.builder()
                .rawResumeText(session.getRawResumeText())
                .jobDescription(session.getJobDescription())
                .jobTitle(session.getJobTitle())
                .companyName(session.getCompanyName())
                .customPrompt(session.getCustomPrompt())
                .build();

        List<AgentResult> agentResults = new ArrayList<>();

        // Phase 1: Analyze job description
        JobAnalysis jobAnalysis = runAgent(agentResults, AgentType.JOB_ANALYZER,
                () -> jobAnalyzerAgent.execute(context));

        // Phase 2: Rewrite resume
        session.setStatus(ProcessingStatus.REWRITING);
        sessionRepository.save(session);

        String optimizedContent = runAgent(agentResults, AgentType.REWRITER,
                () -> rewriterAgent.execute(ResumeRewriterAgent.RewriteInput.builder()
                        .context(context)
                        .jobAnalysis(jobAnalysis)
                        .build()));

        // Phase 3: Score the result
        session.setStatus(ProcessingStatus.SCORING);
        sessionRepository.save(session);

        AtsScorerAgent.ScoringResult scoring = runAgent(agentResults, AgentType.ATS_SCORER,
                () -> atsScorerAgent.execute(AtsScorerAgent.ScorerInput.builder()
                        .optimizedResume(optimizedContent)
                        .jobDescription(session.getJobDescription())
                        .originalResume(session.getRawResumeText())
                        .build()));

        // Persist version
        int nextVersion = versionRepository.findMaxVersionNumberBySessionId(sessionId).orElse(0) + 1;
        ResumeVersion version = ResumeVersion.builder()
                .session(session)
                .versionNumber(nextVersion)
                .optimizedContent(optimizedContent)
                .atsScore(scoring != null ? scoring.getAtsScore() : null)
                .matchScore(scoring != null ? scoring.getMatchScore() : null)
                .reasoning(scoring != null ? scoring.getReasoning() : null)
                .build();

        version = versionRepository.save(version);

        // Attach agent results
        for (AgentResult ar : agentResults) {
            ar.setVersion(version);
        }
        version.getAgentResults().addAll(agentResults);
        versionRepository.save(version);

        // Generate and store PDF
        String pdfPath = null;
        try {
            byte[] pdfBytes = pdfGenerationService.generatePdf(
                    optimizedContent,
                    session.getSessionName(),
                    session.getJobTitle(),
                    session.getCompanyName()
            );
            pdfPath = storageService.storePdf(pdfBytes, sessionId, nextVersion);
            version.setPdfPath(pdfPath);
            versionRepository.save(version);
        } catch (Exception e) {
            log.warn("PDF generation failed for session {} v{} — continuing without PDF: {}",
                    sessionId, nextVersion, e.getMessage());
        }

        session.setStatus(ProcessingStatus.COMPLETED);
        sessionRepository.save(session);

        log.info("Optimization completed for session {} — version {}, ATS score: {}, PDF: {}",
                sessionId, nextVersion, scoring != null ? scoring.getAtsScore() : "N/A",
                pdfPath != null ? "stored" : "unavailable");

        return OptimizationResult.builder()
                .sessionId(sessionId)
                .versionId(version.getId())
                .versionNumber(nextVersion)
                .optimizedContent(optimizedContent)
                .atsScore(scoring != null ? scoring.getAtsScore() : null)
                .matchScore(scoring != null ? scoring.getMatchScore() : null)
                .reasoning(scoring != null ? scoring.getReasoning() : null)
                .missingSkills(scoring != null ? scoring.getMissingSkills() : List.of())
                .improvementSuggestions(scoring != null ? scoring.getImprovementSuggestions() : List.of())
                .keywordsAdded(scoring != null ? scoring.getKeywordsFound() : List.of())
                .jobAnalysis(jobAnalysis)
                .build();
    }

    private <T> T runAgent(List<AgentResult> results, AgentType type, java.util.function.Supplier<T> supplier) {
        long start = Instant.now().toEpochMilli();
        AgentResult agentResult = AgentResult.builder()
                .agentType(type)
                .success(false)
                .build();

        try {
            T output = supplier.get();
            agentResult.setSuccess(true);
            agentResult.setOutputData(output != null ? output.toString() : null);
            results.add(agentResult);
            log.info("Agent {} completed in {}ms", type, Instant.now().toEpochMilli() - start);
            return output;
        } catch (Exception e) {
            log.error("Agent {} failed: {}", type, e.getMessage(), e);
            agentResult.setErrorMessage(e.getMessage());
            agentResult.setExecutionTimeMs(Instant.now().toEpochMilli() - start);
            results.add(agentResult);
            return null;
        } finally {
            agentResult.setExecutionTimeMs(Instant.now().toEpochMilli() - start);
        }
    }
}
