package dev.sanaa.docmind.ingest;

import dev.sanaa.docmind.api.DocMindException;
import dev.sanaa.docmind.config.DocMindProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DocumentIngestService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestService.class);
    private static final int MAX_CHUNKS = 400;

    private final DocumentRepository repository;
    private final DocumentTextExtractor extractor;
    private final DocumentChunker chunker;
    private final VectorStore vectorStore;
    private final JdbcTemplate jdbc;
    private final DocMindProperties properties;

    public DocumentIngestService(DocumentRepository repository, DocumentTextExtractor extractor,
                                 DocumentChunker chunker, VectorStore vectorStore, JdbcTemplate jdbc,
                                 DocMindProperties properties) {
        this.repository = repository;
        this.extractor = extractor;
        this.chunker = chunker;
        this.vectorStore = vectorStore;
        this.jdbc = jdbc;
        this.properties = properties;
    }

    public List<StoredDocument> list() {
        return repository.findAll();
    }

    @Transactional
    public IngestOutcome ingest(String originalName, String contentType, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new DocMindException(HttpStatus.BAD_REQUEST, "That file is empty.");
        }
        String name = sanitize(originalName);
        String sha = sha256(bytes);
        var existing = repository.findByName(name);
        if (existing.isPresent() && existing.get().sha256().equals(sha)) {
            return new IngestOutcome(existing.get(), true);
        }
        if (existing.isPresent()) {
            deleteVectorsAndRow(existing.get().id());
        }

        List<TextChunk> chunks = new ArrayList<>();
        for (PageText page : extractor.extract(name, contentType, bytes)) {
            chunks.addAll(chunker.chunk(page.text(), page.page(),
                    properties.getChunk().getMaxChars(), properties.getChunk().getOverlap()));
        }
        chunks.removeIf(chunk -> chunk.text().isBlank());
        if (chunks.isEmpty()) {
            throw new DocMindException(HttpStatus.UNPROCESSABLE_ENTITY, "No text could be read from that file.");
        }
        if (chunks.size() > MAX_CHUNKS) {
            throw new DocMindException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "That file produced too many chunks. Split it and upload the parts.");
        }

        UUID id = UUID.randomUUID();
        List<Document> vectors = new ArrayList<>();
        for (int index = 0; index < chunks.size(); index++) {
            TextChunk chunk = chunks.get(index);
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("documentId", id.toString());
            metadata.put("documentName", name);
            metadata.put("chunkIndex", index);
            if (chunk.page() != null) {
                metadata.put("page", chunk.page());
            }
            vectors.add(Document.builder()
                    .id(UUID.randomUUID().toString())
                    .text(chunk.text())
                    .metadata(metadata)
                    .build());
        }

        String mediaType = mediaType(name, contentType);
        try {
            vectorStore.add(vectors);
        } catch (RuntimeException exception) {
            throw new DocMindException(HttpStatus.INTERNAL_SERVER_ERROR, indexFailure(exception));
        }
        StoredDocument stored = repository.insert(id, name, mediaType, bytes.length, chunks.size(), sha);
        log.info("Indexed {} ({} chunks)", name, chunks.size());
        return new IngestOutcome(stored, false);
    }

    @Transactional
    public void delete(UUID id) {
        if (repository.findById(id).isEmpty()) {
            throw new DocMindException(HttpStatus.NOT_FOUND, "Document not found.");
        }
        deleteVectorsAndRow(id);
    }

    private void deleteVectorsAndRow(UUID id) {
        List<String> vectorIds = vectorIds(id);
        if (!vectorIds.isEmpty()) {
            vectorStore.delete(vectorIds);
        }
        repository.delete(id);
    }

    private List<String> vectorIds(UUID id) {
        try {
            return jdbc.query(
                    "SELECT id::text FROM vector_store WHERE metadata->>'documentId' = ?",
                    (rs, row) -> rs.getString(1),
                    id.toString());
        } catch (DataAccessException exception) {
            return List.of();
        }
    }

    private static String indexFailure(RuntimeException exception) {
        String detail = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
        return "Indexing failed: " + detail
                + ". If you changed embedding models, restart once with "
                + "SPRING_AI_VECTORSTORE_PGVECTOR_REMOVE_EXISTING_VECTOR_STORE_TABLE=true "
                + "so the vector table matches the new dimension, then load the documents again.";
    }

    static String sanitize(String originalName) {
        String fallback = "document.txt";
        if (originalName == null || originalName.isBlank()) {
            return fallback;
        }
        String name = Path.of(originalName).getFileName().toString().replaceAll("[\\r\\n]", "").trim();
        if (name.isBlank() || ".".equals(name) || "..".equals(name)) {
            return fallback;
        }
        if (name.length() > 180) {
            name = name.substring(name.length() - 180);
        }
        return name;
    }

    private static String mediaType(String name, String contentType) {
        String kind = DocumentTextExtractor.kind(name, contentType);
        return switch (kind) {
            case "pdf" -> "application/pdf";
            case "md" -> "text/markdown";
            default -> "text/plain";
        };
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
