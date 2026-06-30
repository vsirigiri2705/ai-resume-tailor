package com.resumetailor.service;

public interface PdfGenerationService {
    byte[] generatePdf(String resumeText, String sessionName, String jobTitle, String companyName);
}
