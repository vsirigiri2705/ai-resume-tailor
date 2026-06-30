package com.resumetailor.domain.entity;

import com.resumetailor.domain.enums.ProcessingStatus;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "resume_sessions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResumeSession extends BaseEntity {

    @Column(name = "session_name", length = 255)
    private String sessionName;

    @Column(name = "original_filename", length = 255)
    private String originalFilename;

    @Column(name = "file_path", length = 512)
    private String filePath;

    @Column(name = "file_type", length = 20)
    private String fileType;

    @Column(name = "raw_resume_text", columnDefinition = "TEXT")
    private String rawResumeText;

    @Column(name = "job_description", columnDefinition = "TEXT")
    private String jobDescription;

    @Column(name = "job_title", length = 255)
    private String jobTitle;

    @Column(name = "company_name", length = 255)
    private String companyName;

    @Column(name = "custom_prompt", columnDefinition = "TEXT")
    private String customPrompt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private ProcessingStatus status = ProcessingStatus.PENDING;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ResumeVersion> versions = new ArrayList<>();
}
