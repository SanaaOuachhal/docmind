package dev.sanaa.docmind.rag;

import org.springframework.stereotype.Component;

@Component
public class CitationFormatter {

    public String label(Citation citation) {
        String where = citation.page() != null
                ? "p. " + citation.page()
                : "chunk " + (citation.chunkIndex() + 1);
        return "[" + citation.number() + "] " + citation.documentName() + " · " + where;
    }

    public String snippet(String text, int maxChars) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String collapsed = text.replaceAll("\\s+", " ").trim();
        if (collapsed.length() <= maxChars) {
            return collapsed;
        }
        int cut = collapsed.lastIndexOf(' ', maxChars);
        if (cut < maxChars / 2) {
            cut = maxChars;
        }
        return collapsed.substring(0, cut).trim() + "…";
    }
}
