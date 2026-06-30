package com.resumetailor.service.impl;

import com.resumetailor.exception.ResumeProcessingException;
import com.resumetailor.service.PdfGenerationService;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class PdfGenerationServiceImpl implements PdfGenerationService {

    private static final float PAGE_WIDTH = PDRectangle.LETTER.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.LETTER.getHeight();
    private static final float MARGIN_LEFT = 60f;
    private static final float MARGIN_RIGHT = 60f;
    private static final float MARGIN_TOP = 60f;
    private static final float MARGIN_BOTTOM = 55f;
    private static final float CONTENT_WIDTH = PAGE_WIDTH - MARGIN_LEFT - MARGIN_RIGHT;

    private static final float FONT_NAME_SIZE = 20f;
    private static final float FONT_SECTION_SIZE = 11f;
    private static final float FONT_BODY_SIZE = 10f;

    private static final float LINE_BODY = 14f;
    private static final float LINE_BULLET = 13f;
    private static final float SECTION_GAP_BEFORE = 10f;
    private static final float SECTION_GAP_AFTER = 5f;
    private static final float PARA_GAP = 3f;

    private static final Set<String> SECTION_KEYWORDS = Set.of(
            "SUMMARY", "OBJECTIVE", "PROFESSIONAL SUMMARY", "CAREER SUMMARY",
            "PROFILE", "ABOUT ME",
            "EXPERIENCE", "WORK EXPERIENCE", "PROFESSIONAL EXPERIENCE", "EMPLOYMENT HISTORY",
            "EDUCATION", "ACADEMIC BACKGROUND", "ACADEMIC HISTORY",
            "SKILLS", "TECHNICAL SKILLS", "CORE COMPETENCIES", "KEY SKILLS",
            "CERTIFICATIONS", "CERTIFICATES", "LICENSES & CERTIFICATIONS",
            "PROJECTS", "KEY PROJECTS", "NOTABLE PROJECTS", "PERSONAL PROJECTS",
            "AWARDS", "ACHIEVEMENTS", "HONORS & AWARDS",
            "PUBLICATIONS", "VOLUNTEER", "VOLUNTEER EXPERIENCE",
            "LANGUAGES", "INTERESTS", "ADDITIONAL INFORMATION"
    );

    @Override
    public byte[] generatePdf(String resumeText, String sessionName, String jobTitle, String companyName) {
        log.info("Generating PDF for session '{}' — {} chars of resume text", sessionName, resumeText.length());

        try (PDDocument doc = new PDDocument()) {
            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            List<String> rawLines = List.of(resumeText.split("\n"));

            // -- Renderer state --
            PDPage page = addPage(doc);
            PDPageContentStream cs = new PDPageContentStream(doc, page);
            float y = PAGE_HEIGHT - MARGIN_TOP;
            boolean nameWritten = false;

            for (String rawLine : rawLines) {
                String line = rawLine.trim();

                if (line.isEmpty()) {
                    y -= PARA_GAP;
                    continue;
                }

                // Page overflow guard
                if (y < MARGIN_BOTTOM + LINE_BODY) {
                    cs.close();
                    page = addPage(doc);
                    cs = new PDPageContentStream(doc, page);
                    y = PAGE_HEIGHT - MARGIN_TOP;
                }

                // First non-empty line → candidate name
                if (!nameWritten) {
                    y = writeLine(cs, fontBold, FONT_NAME_SIZE, MARGIN_LEFT, y, sanitize(line));
                    y -= 4;
                    drawHRule(cs, y, 1.2f);
                    y -= 10;
                    nameWritten = true;
                    continue;
                }

                // Section header
                if (isSectionHeader(line)) {
                    y -= SECTION_GAP_BEFORE;
                    if (y < MARGIN_BOTTOM + LINE_BODY * 2) {
                        cs.close();
                        page = addPage(doc);
                        cs = new PDPageContentStream(doc, page);
                        y = PAGE_HEIGHT - MARGIN_TOP;
                    }
                    y = writeLine(cs, fontBold, FONT_SECTION_SIZE, MARGIN_LEFT, y, sanitize(line.toUpperCase()));
                    y -= 2;
                    drawHRule(cs, y, 0.5f);
                    y -= SECTION_GAP_AFTER;
                    continue;
                }

                // Bullet point
                if (line.startsWith("- ") || line.startsWith("• ") || line.startsWith("* ")) {
                    String text = "•  " + line.substring(2).trim();
                    List<String> chunks = wrap(text, fontRegular, FONT_BODY_SIZE, CONTENT_WIDTH - 14);
                    for (String chunk : chunks) {
                        if (y < MARGIN_BOTTOM + LINE_BODY) {
                            cs.close();
                            page = addPage(doc);
                            cs = new PDPageContentStream(doc, page);
                            y = PAGE_HEIGHT - MARGIN_TOP;
                        }
                        y = writeLine(cs, fontRegular, FONT_BODY_SIZE, MARGIN_LEFT + 14, y, sanitize(chunk));
                    }
                    continue;
                }

                // Sub-header (job title / company / date line)
                boolean isSubheader = looksLikeSubheader(line);
                PDType1Font font = isSubheader ? fontBold : fontRegular;
                List<String> chunks = wrap(line, font, FONT_BODY_SIZE, CONTENT_WIDTH);
                for (String chunk : chunks) {
                    if (y < MARGIN_BOTTOM + LINE_BODY) {
                        cs.close();
                        page = addPage(doc);
                        cs = new PDPageContentStream(doc, page);
                        y = PAGE_HEIGHT - MARGIN_TOP;
                    }
                    y = writeLine(cs, font, FONT_BODY_SIZE, MARGIN_LEFT, y, sanitize(chunk));
                }
            }

            cs.close();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            doc.save(baos);
            log.info("PDF generated — {} bytes, {} page(s)", baos.size(), doc.getNumberOfPages());
            return baos.toByteArray();

        } catch (IOException e) {
            throw new ResumeProcessingException("PDF generation failed: " + e.getMessage(), e);
        }
    }

    // -- helpers --

    private PDPage addPage(PDDocument doc) {
        PDPage p = new PDPage(PDRectangle.LETTER);
        doc.addPage(p);
        return p;
    }

    private float writeLine(PDPageContentStream cs, PDType1Font font, float size,
                            float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
        return y - (size + (size == FONT_BODY_SIZE ? LINE_BODY - FONT_BODY_SIZE : 4));
    }

    private void drawHRule(PDPageContentStream cs, float y, float width) throws IOException {
        cs.setLineWidth(width);
        cs.moveTo(MARGIN_LEFT, y);
        cs.lineTo(PAGE_WIDTH - MARGIN_RIGHT, y);
        cs.stroke();
    }

    private boolean isSectionHeader(String line) {
        String normalized = line.trim().toUpperCase().replaceAll("[:\\-_]+$", "").trim();
        if (SECTION_KEYWORDS.contains(normalized)) return true;
        // All-caps short line with no digits-only content
        return line.length() < 45
                && line.equals(line.toUpperCase())
                && line.matches(".*[A-Z]{2,}.*")
                && !line.matches(".*\\d{4}.*");
    }

    private boolean looksLikeSubheader(String line) {
        return line.length() < 120 && (line.contains(" | ") || line.contains(" – ") || line.contains(" — "));
    }

    private List<String> wrap(String text, PDType1Font font, float size, float maxWidth) {
        List<String> lines = new ArrayList<>();
        String[] words = text.split(" ");
        StringBuilder cur = new StringBuilder();

        for (String word : words) {
            String candidate = cur.isEmpty() ? word : cur + " " + word;
            try {
                float w = font.getStringWidth(candidate) / 1000f * size;
                if (w > maxWidth && !cur.isEmpty()) {
                    lines.add(cur.toString());
                    cur = new StringBuilder(word);
                } else {
                    cur = new StringBuilder(candidate);
                }
            } catch (IOException e) {
                cur.append(" ").append(word);
            }
        }
        if (!cur.isEmpty()) lines.add(cur.toString());
        return lines.isEmpty() ? List.of(text) : lines;
    }

    private String sanitize(String text) {
        return text
                .replace('–', '-').replace('—', '-')
                .replace('‘', '\'').replace('’', '\'')
                .replace('“', '"').replace('”', '"')
                .replace('•', '*').replace('·', '*')
                .replace(' ', ' ').replace('…', '...')
                .replaceAll("[^ -ÿ]", "");
    }
}
