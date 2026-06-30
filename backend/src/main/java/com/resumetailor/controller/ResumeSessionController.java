package com.resumetailor.controller;

import com.resumetailor.domain.dto.request.CreateSessionRequest;
import com.resumetailor.domain.dto.response.ApiResponse;
import com.resumetailor.domain.dto.response.OptimizationResult;
import com.resumetailor.domain.dto.response.SessionResponse;
import com.resumetailor.domain.dto.response.VersionSummaryResponse;
import com.resumetailor.service.ResumeSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
@Tag(name = "Resume Sessions", description = "Manage resume optimization sessions")
public class ResumeSessionController {

    private final ResumeSessionService sessionService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a resume and create an optimization session")
    public ResponseEntity<ApiResponse<SessionResponse>> createSession(
            @RequestPart("file") MultipartFile file,
            @RequestPart("request") @Valid CreateSessionRequest request) {
        log.info("POST /api/v1/sessions — file: {}, size: {} bytes",
                file.getOriginalFilename(), file.getSize());
        SessionResponse response = sessionService.createSession(file, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Session created successfully", response));
    }

    @PostMapping("/{sessionId}/optimize")
    @Operation(summary = "Trigger AI optimization pipeline for a session")
    public ResponseEntity<ApiResponse<OptimizationResult>> optimize(@PathVariable UUID sessionId) {
        log.info("POST /api/v1/sessions/{}/optimize", sessionId);
        OptimizationResult result = sessionService.runOptimization(sessionId);
        return ResponseEntity.ok(ApiResponse.success("Resume optimized successfully", result));
    }

    @GetMapping("/{sessionId}")
    @Operation(summary = "Get session details")
    public ResponseEntity<ApiResponse<SessionResponse>> getSession(@PathVariable UUID sessionId) {
        return ResponseEntity.ok(ApiResponse.success(sessionService.getSession(sessionId)));
    }

    @GetMapping
    @Operation(summary = "List all sessions paginated")
    public ResponseEntity<ApiResponse<Page<SessionResponse>>> listSessions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<SessionResponse> sessions = sessionService.listSessions(
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.success(sessions));
    }

    @GetMapping("/{sessionId}/versions")
    @Operation(summary = "Get version history for a session")
    public ResponseEntity<ApiResponse<List<VersionSummaryResponse>>> getVersionHistory(
            @PathVariable UUID sessionId) {
        return ResponseEntity.ok(ApiResponse.success(sessionService.getVersionHistory(sessionId)));
    }

    @DeleteMapping("/{sessionId}")
    @Operation(summary = "Delete a session and its associated files")
    public ResponseEntity<ApiResponse<Void>> deleteSession(@PathVariable UUID sessionId) {
        sessionService.deleteSession(sessionId);
        return ResponseEntity.ok(ApiResponse.success("Session deleted successfully", null));
    }
}
