package dev.sanaa.docmind.ingest;

import dev.sanaa.docmind.api.DocMindException;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class DocumentTextExtractor {

    public List<PageText> extract(String filename, String contentType, byte[] bytes) {
        String kind = kind(filename, contentType);
        return switch (kind) {
            case "pdf" -> readPdf(filename, bytes);
            case "md", "txt" -> List.of(new PageText(decode(bytes), null));
            default -> throw new DocMindException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Upload a PDF, Markdown, or plain text file.");
        };
    }

    public static String kind(String filename, String contentType) {
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        String type = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        if (name.endsWith(".pdf") || type.contains("pdf")) {
            return "pdf";
        }
        if (name.endsWith(".md") || name.endsWith(".markdown") || type.contains("markdown")) {
            return "md";
        }
        if (name.endsWith(".txt") || type.startsWith("text/plain")) {
            return "txt";
        }
        return "unknown";
    }

    private static String decode(byte[] bytes) {
        String text = new String(bytes, StandardCharsets.UTF_8);
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            return text.substring(1);
        }
        return text;
    }

    private static List<PageText> readPdf(String filename, byte[] bytes) {
        try {
            ByteArrayResource resource = new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };
            PagePdfDocumentReader reader = new PagePdfDocumentReader(resource);
            List<PageText> pages = new ArrayList<>();
            int fallbackPage = 1;
            for (Document document : reader.get()) {
                String text = document.getText() == null ? "" : document.getText().trim();
                if (text.isBlank()) {
                    fallbackPage++;
                    continue;
                }
                Object rawPage = document.getMetadata().get("page_number");
                Integer page = rawPage instanceof Number number ? number.intValue() : fallbackPage;
                pages.add(new PageText(text, page));
                fallbackPage++;
            }
            return pages;
        } catch (RuntimeException exception) {
            throw new DocMindException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Could not read that PDF. Scanned pages without a text layer are not supported yet.");
        }
    }
}
