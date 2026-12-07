package dev.sanaa.docmind.rag;

import org.springframework.ai.document.Document;

public record RankedDocument(Document document, double score) {
}
