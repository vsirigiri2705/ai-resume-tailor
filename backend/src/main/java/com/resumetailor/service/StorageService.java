package com.resumetailor.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.UUID;

public interface StorageService {
    String store(MultipartFile file, UUID sessionId);
    InputStream retrieve(String filePath);
    void delete(String filePath);
    String storePdf(byte[] content, UUID sessionId, int versionNumber);
}
