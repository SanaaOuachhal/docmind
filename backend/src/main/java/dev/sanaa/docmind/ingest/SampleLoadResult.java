package dev.sanaa.docmind.ingest;

import java.util.List;

public record SampleLoadResult(List<StoredDocument> loaded, List<StoredDocument> skipped) {
}
