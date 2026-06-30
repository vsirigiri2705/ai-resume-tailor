package com.resumetailor.domain.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateSessionRequest {

    @NotBlank(message = "Job description is required")
    @Size(min = 50, max = 10000, message = "Job description must be between 50 and 10000 characters")
    private String jobDescription;

    @Size(max = 255, message = "Job title must not exceed 255 characters")
    private String jobTitle;

    @Size(max = 255, message = "Company name must not exceed 255 characters")
    private String companyName;

    @Size(max = 2000, message = "Custom prompt must not exceed 2000 characters")
    private String customPrompt;

    @Size(max = 100, message = "Session name must not exceed 100 characters")
    private String sessionName;
}
