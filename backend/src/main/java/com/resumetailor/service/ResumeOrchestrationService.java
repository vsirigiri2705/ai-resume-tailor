package com.resumetailor.service;

import com.resumetailor.domain.dto.response.OptimizationResult;

import java.util.UUID;

public interface ResumeOrchestrationService {
    OptimizationResult optimize(UUID sessionId);
}
