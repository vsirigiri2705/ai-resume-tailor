package com.resumetailor.service.impl;

import com.resumetailor.domain.dto.request.CreateSessionRequest;
import com.resumetailor.domain.dto.response.OptimizationResult;
import com.resumetailor.domain.dto.response.SessionResponse;
import com.resumetailor.domain.dto.response.VersionSummaryResponse;
import com.resumetailor.domain.entity.ResumeSession;
import com.resumetailor.domain.enums.ProcessingStatus;
import com.resumetailor.exception.ResourceNotFoundException;
import com.resumetailor.repository.ResumeSessionRepository;
import com.resumetailor.repository.ResumeVersionRepository;
import com.resumetailor.service.FileParserService;
import com.resumetailor.service.ResumeOrchestrationService;
import com.resumetailor.service.ResumeSessionService;
import com.resumetailor.service.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeSessionServiceImpl implements ResumeSessionService {

    private final ResumeSessionRepository sessionRepository;
    private final ResumeVersionRepository versionRepository;
    private final StorageService storageService;
    private final FileParserService fileParserService;
    private final ResumeOrchestrationService orchestrationService;

    @Override
    @Transactional
    public SessionResponse createSession(MultipartFile file, CreateSessionRequest request) {
        log.info("Creating new session for file: {}", file.getOriginalFilename());

        String filePath = storageService.store(file, UUID.randomUUID());
        String fileType = getFileExtension(Objects.requireNonNull(file.getOriginalFilename()));

        String rawText;
        try {
            rawText = fileParserService.extractText(file);
        } catch (Exception e) {
            log.error("Failed to parse resume file", e);
            throw e;
        }

        String sessionName = request.getSessionName() != null
                ? request.getSessionName()
                : buildDefaultSessionName(request.getJobTitle(), request.getCompanyName());

        ResumeSession session = ResumeSession.builder()
                .sessionName(sessionName)
                .originalFilename(file.getOriginalFilename())
                .filePath(filePath)
                .fileType(fileType)
                .rawResumeText(rawText)
                .jobDescription(request.getJobDescription())
                .jobTitle(request.getJobTitle())
                .companyName(request.getCompanyName())
                .customPrompt(request.getCustomPrompt())
                .status(ProcessingStatus.PENDING)
                .build();

        session = sessionRepository.save(session);
        log.info("Created session: {}", session.getId());
        return toSessionResponse(session);
    }

    @Override
    @Transactional
    public OptimizationResult runOptimization(UUID sessionId) {
        log.info("Running optimization for session: {}", sessionId);
        return orchestrationService.optimize(sessionId);
    }

    @Override
    @Transactional(readOnly = true)
    public SessionResponse getSession(UUID sessionId) {
        ResumeSession session = sessionRepository.findByIdWithVersions(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));
        return toSessionResponse(session);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SessionResponse> listSessions(Pageable pageable) {
        return sessionRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(this::toSessionResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VersionSummaryResponse> getVersionHistory(UUID sessionId) {
        if (!sessionRepository.existsById(sessionId)) {
            throw new ResourceNotFoundException("Session not found: " + sessionId);
        }
        return versionRepository.findBySessionIdOrderByVersionNumberDesc(sessionId)
                .stream()
                .map(v -> VersionSummaryResponse.builder()
                        .id(v.getId())
                        .versionNumber(v.getVersionNumber())
                        .atsScore(v.getAtsScore())
                        .matchScore(v.getMatchScore())
                        .createdAt(v.getCreatedAt())
                        .build())
                .toList();
    }

    @Override
    @Transactional
    public void deleteSession(UUID sessionId) {
        ResumeSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));

        if (session.getFilePath() != null) {
            storageService.delete(session.getFilePath());
        }

        sessionRepository.delete(session);
        log.info("Deleted session: {}", sessionId);
    }

    private SessionResponse toSessionResponse(ResumeSession session) {
        List<VersionSummaryResponse> versionSummaries = session.getVersions() == null ? List.of()
                : session.getVersions().stream()
                .map(v -> VersionSummaryResponse.builder()
                        .id(v.getId())
                        .versionNumber(v.getVersionNumber())
                        .atsScore(v.getAtsScore())
                        .matchScore(v.getMatchScore())
                        .createdAt(v.getCreatedAt())
                        .build())
                .toList();

        return SessionResponse.builder()
                .id(session.getId())
                .sessionName(session.getSessionName())
                .originalFilename(session.getOriginalFilename())
                .fileType(session.getFileType())
                .jobTitle(session.getJobTitle())
                .companyName(session.getCompanyName())
                .jobDescription(session.getJobDescription())
                .status(session.getStatus())
                .errorMessage(session.getErrorMessage())
                .createdAt(session.getCreatedAt())
                .updatedAt(session.getUpdatedAt())
                .versions(versionSummaries)
                .build();
    }

    private String getFileExtension(String filename) {
        int i = filename.lastIndexOf('.');
        return i >= 0 ? filename.substring(i + 1).toLowerCase() : "";
    }

    private String buildDefaultSessionName(String jobTitle, String company) {
        if (jobTitle != null && company != null) return jobTitle + " @ " + company;
        if (jobTitle != null) return jobTitle;
        if (company != null) return company;
        return "Resume " + java.time.LocalDate.now();
    }
}
