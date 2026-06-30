package com.resumetailor.service.impl;

import com.resumetailor.exception.ResumeProcessingException;
import com.resumetailor.service.StorageService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Slf4j
@Service
public class LocalStorageServiceImpl implements StorageService {

    @Value("${app.storage.upload-dir:./uploads}")
    private String uploadDir;

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(Paths.get(uploadDir));
            Files.createDirectories(Paths.get(uploadDir, "resumes"));
            Files.createDirectories(Paths.get(uploadDir, "generated"));
            log.info("Storage directories initialized at: {}", uploadDir);
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize storage directories", e);
        }
    }

    @Override
    public String store(MultipartFile file, UUID sessionId) {
        String extension = getExtension(file.getOriginalFilename());
        String filename = sessionId + "." + extension;
        Path targetPath = Paths.get(uploadDir, "resumes", filename);

        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            log.info("Stored file: {}", targetPath);
            return targetPath.toString();
        } catch (IOException e) {
            throw new ResumeProcessingException("Failed to store file: " + e.getMessage(), e);
        }
    }

    @Override
    public InputStream retrieve(String filePath) {
        try {
            return new FileInputStream(filePath);
        } catch (IOException e) {
            throw new ResumeProcessingException("File not found: " + filePath, e);
        }
    }

    @Override
    public void delete(String filePath) {
        try {
            Files.deleteIfExists(Paths.get(filePath));
        } catch (IOException e) {
            log.warn("Could not delete file: {}", filePath, e);
        }
    }

    @Override
    public String storePdf(byte[] content, UUID sessionId, int versionNumber) {
        String filename = sessionId + "_v" + versionNumber + ".pdf";
        Path targetPath = Paths.get(uploadDir, "generated", filename);

        try {
            Files.write(targetPath, content);
            log.info("Stored generated PDF: {}", targetPath);
            return targetPath.toString();
        } catch (IOException e) {
            throw new ResumeProcessingException("Failed to store generated PDF: " + e.getMessage(), e);
        }
    }

    private String getExtension(String filename) {
        if (filename == null) return "pdf";
        int dotIndex = filename.lastIndexOf('.');
        return dotIndex >= 0 ? filename.substring(dotIndex + 1).toLowerCase() : "pdf";
    }
}
