package com.resumetailor.controller;

import com.resumetailor.domain.dto.response.ApiResponse;
import com.resumetailor.domain.entity.ResumeVersion;
import com.resumetailor.exception.ResourceNotFoundException;
import com.resumetailor.repository.ResumeVersionRepository;
import com.resumetailor.service.StorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/versions")
@RequiredArgsConstructor
@Tag(name = "Resume Versions", description = "Access specific resume versions and their content")
public class ResumeVersionController {

    private final ResumeVersionRepository versionRepository;
    private final StorageService storageService;

    @GetMapping("/{versionId}")
    @Operation(summary = "Get full version details including optimized content")
    public ResponseEntity<ApiResponse<ResumeVersion>> getVersion(@PathVariable UUID versionId) {
        ResumeVersion version = versionRepository.findByIdWithAgentResults(versionId)
                .orElseThrow(() -> new ResourceNotFoundException("Version not found: " + versionId));
        return ResponseEntity.ok(ApiResponse.success(version));
    }

    @GetMapping("/{versionId}/pdf")
    @Operation(summary = "Download the generated PDF for a resume version")
    public ResponseEntity<InputStreamResource> downloadPdf(@PathVariable UUID versionId) {
        ResumeVersion version = versionRepository.findById(versionId)
                .orElseThrow(() -> new ResourceNotFoundException("Version not found: " + versionId));

        if (version.getPdfPath() == null) {
            throw new ResourceNotFoundException("No PDF available for version: " + versionId);
        }

        InputStreamResource resource = new InputStreamResource(storageService.retrieve(version.getPdfPath()));
        String filename = "resume_v" + version.getVersionNumber() + ".pdf";

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(resource);
    }
}
