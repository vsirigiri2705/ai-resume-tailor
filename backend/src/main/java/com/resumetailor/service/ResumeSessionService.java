package com.resumetailor.service;

import com.resumetailor.domain.dto.request.CreateSessionRequest;
import com.resumetailor.domain.dto.response.OptimizationResult;
import com.resumetailor.domain.dto.response.SessionResponse;
import com.resumetailor.domain.dto.response.VersionSummaryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface ResumeSessionService {
    SessionResponse createSession(MultipartFile file, CreateSessionRequest request);
    OptimizationResult runOptimization(UUID sessionId);
    SessionResponse getSession(UUID sessionId);
    Page<SessionResponse> listSessions(Pageable pageable);
    List<VersionSummaryResponse> getVersionHistory(UUID sessionId);
    void deleteSession(UUID sessionId);
}
