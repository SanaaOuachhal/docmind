package dev.sanaa.docmind.ingest;

import java.time.Instant;
import java.util.UUID;

public record StoredDocument(
        UUID id,
        String name,
        String mediaType,
        long byteSize,
        int chunkCount,
        String sha256,
        Instant createdAt
) {
}
