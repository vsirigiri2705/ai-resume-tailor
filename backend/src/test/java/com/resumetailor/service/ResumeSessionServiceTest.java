package com.resumetailor.service;

import com.resumetailor.domain.dto.request.CreateSessionRequest;
import com.resumetailor.domain.dto.response.SessionResponse;
import com.resumetailor.domain.entity.ResumeSession;
import com.resumetailor.domain.enums.ProcessingStatus;
import com.resumetailor.repository.ResumeSessionRepository;
import com.resumetailor.repository.ResumeVersionRepository;
import com.resumetailor.service.impl.ResumeSessionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeSessionServiceTest {

    @Mock private ResumeSessionRepository sessionRepository;
    @Mock private ResumeVersionRepository versionRepository;
    @Mock private StorageService storageService;
    @Mock private FileParserService fileParserService;
    @Mock private ResumeOrchestrationService orchestrationService;

    private ResumeSessionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ResumeSessionServiceImpl(
                sessionRepository, versionRepository,
                storageService, fileParserService, orchestrationService);
    }

    @Test
    void createSession_shouldPersistSessionWithParsedText() {
        MultipartFile file = new MockMultipartFile(
                "resume", "resume.pdf", "application/pdf", "pdf-content".getBytes());

        CreateSessionRequest request = new CreateSessionRequest();
        request.setJobDescription("We are looking for a senior Java engineer with 5+ years of experience in Spring Boot.");
        request.setJobTitle("Senior Java Engineer");
        request.setCompanyName("Acme Corp");

        when(storageService.store(any(), any())).thenReturn("/uploads/test.pdf");
        when(fileParserService.extractText(any())).thenReturn("John Doe\nSenior Software Engineer\n10 years Java experience");

        UUID sessionId = UUID.randomUUID();
        ResumeSession savedSession = ResumeSession.builder()
                .sessionName("Senior Java Engineer @ Acme Corp")
                .originalFilename("resume.pdf")
                .fileType("pdf")
                .jobTitle("Senior Java Engineer")
                .companyName("Acme Corp")
                .status(ProcessingStatus.PENDING)
                .build();

        // Use reflection to set the ID for test
        when(sessionRepository.save(any())).thenReturn(savedSession);

        SessionResponse response = service.createSession(file, request);

        assertThat(response).isNotNull();
        assertThat(response.getJobTitle()).isEqualTo("Senior Java Engineer");
        assertThat(response.getStatus()).isEqualTo(ProcessingStatus.PENDING);
        verify(fileParserService, times(1)).extractText(file);
        verify(sessionRepository, times(1)).save(any(ResumeSession.class));
    }
}
