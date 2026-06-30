package com.resumetailor.domain.dto.response;

import com.resumetailor.domain.enums.ProcessingStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class SessionResponse {
    private UUID id;
    private String sessionName;
    private String originalFilename;
    private String fileType;
    private String jobTitle;
    private String companyName;
    private String jobDescription;
    private ProcessingStatus status;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<VersionSummaryResponse> versions;
}
