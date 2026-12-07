package dev.sanaa.docmind.ingest;

public record IngestOutcome(StoredDocument document, boolean skipped) {
}
