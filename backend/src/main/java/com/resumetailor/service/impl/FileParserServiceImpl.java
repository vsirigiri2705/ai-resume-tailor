package com.resumetailor.service.impl;

import com.resumetailor.exception.ResumeProcessingException;
import com.resumetailor.service.FileParserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

@Slf4j
@Service
public class FileParserServiceImpl implements FileParserService {

    @Override
    public String extractText(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename == null) {
            throw new ResumeProcessingException("File has no name");
        }

        try (InputStream is = file.getInputStream()) {
            if (filename.toLowerCase().endsWith(".pdf")) {
                return extractFromPdf(is);
            } else if (filename.toLowerCase().endsWith(".docx")) {
                return extractFromDocx(is);
            } else {
                throw new ResumeProcessingException("Unsupported file type. Only PDF and DOCX are supported.");
            }
        } catch (IOException e) {
            throw new ResumeProcessingException("Failed to read file: " + e.getMessage(), e);
        }
    }

    @Override
    public String extractTextFromPath(String filePath, String fileType) {
        try (InputStream is = new FileInputStream(filePath)) {
            if ("pdf".equalsIgnoreCase(fileType)) {
                return extractFromPdf(is);
            } else if ("docx".equalsIgnoreCase(fileType)) {
                return extractFromDocx(is);
            } else {
                throw new ResumeProcessingException("Unsupported file type: " + fileType);
            }
        } catch (IOException e) {
            throw new ResumeProcessingException("Failed to read file from path: " + e.getMessage(), e);
        }
    }

    private String extractFromPdf(InputStream is) throws IOException {
        try (PDDocument doc = Loader.loadPDF(is.readAllBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(doc);
            log.debug("Extracted {} characters from PDF", text.length());
            return text.trim();
        }
    }

    private String extractFromDocx(InputStream is) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(is);
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            String text = extractor.getText();
            log.debug("Extracted {} characters from DOCX", text.length());
            return text.trim();
        }
    }
}
