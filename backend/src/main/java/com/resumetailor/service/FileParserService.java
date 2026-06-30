package com.resumetailor.service;

import org.springframework.web.multipart.MultipartFile;

public interface FileParserService {
    String extractText(MultipartFile file);
    String extractTextFromPath(String filePath, String fileType);
}
