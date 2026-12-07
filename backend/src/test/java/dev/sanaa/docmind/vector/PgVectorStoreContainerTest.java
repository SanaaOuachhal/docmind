package dev.sanaa.docmind.vector;

import dev.sanaa.docmind.embedding.DeterministicHashEmbeddingModel;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
class PgVectorStoreContainerTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:pg16").asCompatibleSubstituteFor("postgres"));

    @Test
    void similaritySearchReturnsTheLeavePassage() throws Exception {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setUrl(POSTGRES.getJdbcUrl());
        dataSource.setUsername(POSTGRES.getUsername());
        dataSource.setPassword(POSTGRES.getPassword());
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);

        DeterministicHashEmbeddingModel embeddings = new DeterministicHashEmbeddingModel(384, null);
        PgVectorStore store = PgVectorStore.builder(jdbc, embeddings)
                .dimensions(384)
                .distanceType(PgVectorStore.PgDistanceType.COSINE_DISTANCE)
                .indexType(PgVectorStore.PgIndexType.NONE)
                .initializeSchema(true)
                .removeExistingVectorStoreTable(true)
                .build();
        store.afterPropertiesSet();

        String leaveId = UUID.randomUUID().toString();
        store.add(List.of(
                Document.builder()
                        .id(leaveId)
                        .text("Full-time employees receive 25 working days of paid annual leave per calendar year.")
                        .metadata(Map.of("documentId", "hr", "documentName", "atlas-forge-hr-policy.md", "chunkIndex", 0))
                        .build(),
                Document.builder()
                        .id(UUID.randomUUID().toString())
                        .text("Webhooks are signed with HMAC-SHA256 and the digest is sent in a header.")
                        .metadata(Map.of("documentId", "api", "documentName", "atlas-forge-platform-api.md", "chunkIndex", 0))
                        .build()
        ));

        List<Document> hits = store.similaritySearch(SearchRequest.builder()
                .query("How many days of paid annual leave do employees receive?")
                .topK(2)
                .similarityThreshold(0.0)
                .build());

        assertThat(hits).isNotEmpty();
        assertThat(hits.get(0).getText()).contains("25 working days");
        assertThat(hits.get(0).getMetadata()).containsEntry("documentName", "atlas-forge-hr-policy.md");

        store.delete(List.of(leaveId));
        Integer remaining = jdbc.queryForObject(
                "SELECT COUNT(*) FROM vector_store WHERE metadata->>'documentId' = 'hr'",
                Integer.class);
        assertThat(remaining).isZero();
    }
}
