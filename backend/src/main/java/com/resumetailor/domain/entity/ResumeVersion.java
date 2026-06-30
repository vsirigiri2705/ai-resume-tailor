package com.resumetailor.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "resume_versions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResumeVersion extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private ResumeSession session;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;

    @Column(name = "optimized_content", columnDefinition = "TEXT")
    private String optimizedContent;

    @Column(name = "ats_score")
    private Integer atsScore;

    @Column(name = "match_score")
    private Integer matchScore;

    @Column(name = "reasoning", columnDefinition = "TEXT")
    private String reasoning;

    @Column(name = "pdf_path", length = 512)
    private String pdfPath;

    @Column(name = "docx_path", length = 512)
    private String docxPath;

    @OneToMany(mappedBy = "version", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<AgentResult> agentResults = new ArrayList<>();
}
