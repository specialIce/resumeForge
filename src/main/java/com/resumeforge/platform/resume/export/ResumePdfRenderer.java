package com.resumeforge.platform.resume.export;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

@Component
public class ResumePdfRenderer {

    private static final String FONT_PATH = "fonts/LXGWWenKai-Regular.ttf";
    private static final PDRectangle PAGE_SIZE = PDRectangle.A4;
    private static final float MARGIN = 48f;
    private static final float CONTENT_WIDTH = PAGE_SIZE.getWidth() - 2 * MARGIN;
    private static final float BODY_SIZE = 11f;
    private static final float BODY_LINE_HEIGHT = 17f;

    public byte[] render(JsonNode content, int versionNumber) throws IOException {
        ResumePdfContent resume = ResumePdfContent.from(content);
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try (PDDocument document = new PDDocument();
             InputStream fontInput = new ClassPathResource(FONT_PATH).getInputStream()) {
            PDType0Font font = PDType0Font.load(document, fontInput);

            try (PageWriter writer = new PageWriter(document, font)) {
                writer.paragraph(resume.name(), 26f, 34f);
                writer.paragraph(resume.contact(), BODY_SIZE, BODY_LINE_HEIGHT);
                writer.paragraph("简历版本 " + versionNumber, 10f, BODY_LINE_HEIGHT);

                for (ResumePdfContent.Section section : resume.sections()) {
                    writer.section(section);
                }
            }

            document.save(output);
        }

        return output.toByteArray();
    }

    private static final class PageWriter implements AutoCloseable {

        private final PDDocument document;
        private final PDType0Font font;
        private PDPageContentStream stream;
        private float y;

        private PageWriter(PDDocument document, PDType0Font font) {
            this.document = document;
            this.font = font;
        }

        private void section(ResumePdfContent.Section section) throws IOException {
            if (section.lines().isEmpty()) {
                return;
            }

            float titleLineHeight = 24f;
            y -= 10f;
            ensureSpace(titleLineHeight + BODY_LINE_HEIGHT);
            writeLine(section.title(), 14f, titleLineHeight);

            for (String line : section.lines()) {
                paragraph(line, BODY_SIZE, BODY_LINE_HEIGHT);
            }
        }

        private void paragraph(String text, float size, float lineHeight) throws IOException {
            StringBuilder line = new StringBuilder();
            float lineWidth = 0f;

            for (int offset = 0; offset < text.length();) {
                int next = text.offsetByCodePoints(offset, 1);
                String character = text.substring(offset, next);
                offset = next;

                float width;
                try {
                    width = font.getStringWidth(character) * size / 1000f;
                } catch (IllegalArgumentException missingGlyph) {
                    character = "?";
                    width = font.getStringWidth(character) * size / 1000f;
                }

                if (!line.isEmpty() && lineWidth + width > CONTENT_WIDTH) {
                    writeLine(line.toString().stripTrailing(), size, lineHeight);
                    line.setLength(0);
                    lineWidth = 0f;
                }

                if (line.isEmpty() && character.equals(" ")) {
                    continue;
                }

                line.append(character);
                lineWidth += width;
            }

            if (!line.isEmpty()) {
                writeLine(line.toString().stripTrailing(), size, lineHeight);
            }
        }

        private void writeLine(String text, float size, float lineHeight) throws IOException {
            ensureSpace(lineHeight);
            stream.beginText();
            stream.setFont(font, size);
            stream.newLineAtOffset(MARGIN, y);
            stream.showText(text);
            stream.endText();
            y -= lineHeight;
        }

        private void ensureSpace(float height) throws IOException {
            if (stream != null && y - height >= MARGIN) {
                return;
            }

            close();
            PDPage page = new PDPage(PAGE_SIZE);
            document.addPage(page);
            stream = new PDPageContentStream(document, page);
            y = PAGE_SIZE.getHeight() - MARGIN - 20f;
        }

        @Override
        public void close() throws IOException {
            if (stream != null) {
                PDPageContentStream current = stream;
                stream = null;
                current.close();
            }
        }
    }
}