package dev.sanaa.docmind.ingest;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class DocumentRepository implements DocumentCatalog {

    private static final RowMapper<StoredDocument> MAPPER = (rs, row) -> new StoredDocument(
            rs.getObject("id", UUID.class),
            rs.getString("name"),
            rs.getString("media_type"),
            rs.getLong("byte_size"),
            rs.getInt("chunk_count"),
            rs.getString("sha256"),
            rs.getTimestamp("created_at").toInstant()
    );

    private final JdbcTemplate jdbc;

    public DocumentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long count() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM documents", Long.class);
        return count == null ? 0 : count;
    }

    public List<StoredDocument> findAll() {
        return jdbc.query("SELECT * FROM documents ORDER BY created_at DESC, name ASC", MAPPER);
    }

    public Optional<StoredDocument> findById(UUID id) {
        List<StoredDocument> rows = jdbc.query("SELECT * FROM documents WHERE id = ?", MAPPER, id);
        return rows.stream().findFirst();
    }

    public Optional<StoredDocument> findByName(String name) {
        List<StoredDocument> rows = jdbc.query("SELECT * FROM documents WHERE name = ?", MAPPER, name);
        return rows.stream().findFirst();
    }

    public StoredDocument insert(UUID id, String name, String mediaType, long byteSize, int chunkCount, String sha256) {
        jdbc.update("""
                INSERT INTO documents (id, name, media_type, byte_size, chunk_count, sha256)
                VALUES (?, ?, ?, ?, ?, ?)
                """, id, name, mediaType, byteSize, chunkCount, sha256);
        return findById(id).orElseThrow();
    }

    public void delete(UUID id) {
        jdbc.update("DELETE FROM documents WHERE id = ?", id);
    }
}
