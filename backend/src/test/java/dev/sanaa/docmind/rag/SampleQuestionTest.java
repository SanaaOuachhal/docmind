package dev.sanaa.docmind.rag;

import dev.sanaa.docmind.config.AiRuntime;
import dev.sanaa.docmind.config.DocMindProperties;
import dev.sanaa.docmind.embedding.DeterministicHashEmbeddingModel;
import dev.sanaa.docmind.ingest.DocumentChunker;
import dev.sanaa.docmind.ingest.TextChunk;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SampleQuestionTest {

    private static RagService rag;

    @BeforeAll
    static void indexSamples() throws IOException {
        DeterministicHashEmbeddingModel embeddings = new DeterministicHashEmbeddingModel(384, null);
        InMemoryVectorStore store = new InMemoryVectorStore(embeddings);
        DocumentChunker chunker = new DocumentChunker();
        List<Document> documents = new ArrayList<>();
        for (String name : List.of(
                "atlas-forge-hr-policy.md",
                "atlas-forge-platform-api.md",
                "atlas-forge-engineering-handbook.md")) {
            String text = new ClassPathResource("samples/" + name).getContentAsString(StandardCharsets.UTF_8);
            List<TextChunk> chunks = chunker.chunk(text, null, 700, 120);
            String documentId = UUID.randomUUID().toString();
            for (int index = 0; index < chunks.size(); index++) {
                documents.add(Document.builder()
                        .id(UUID.randomUUID().toString())
                        .text(chunks.get(index).text())
                        .metadata(Map.of(
                                "documentId", documentId,
                                "documentName", name,
                                "chunkIndex", index))
                        .build());
            }
        }
        store.add(documents);

        DocMindProperties properties = new DocMindProperties();
        RetrievalService retrieval = new RetrievalService(store, new HybridRanker(), properties);
        AiRuntime runtime = new AiRuntime("test", "deterministic-hash", "fnv-hash-384", "extractive", false, 384, null);
        rag = new RagService(retrieval, () -> 3, new CitationFormatter(), new ExtractiveAnswerer(), runtime, properties, null);
    }

    @Test
    void leaveQuestionCitesTheHrPolicy() {
        RagAnswer answer = rag.answer(
                "How many days of paid annual leave do full-time Atlas Forge employees receive?",
                List.of());
        assertThat(answer.answer()).contains("25 working days");
        assertThat(answer.answer()).doesNotContain("Secondary caregivers");
        assertThat(answer.generative()).isFalse();
        assertThat(answer.citations()).isNotEmpty();
        assertThat(answer.citations().get(0).documentName()).contains("hr-policy");
        assertThat(new CitationFormatter().label(answer.citations().get(0))).contains("chunk");
    }

    @Test
    void rateLimitQuestionCitesTheApiGuide() {
        RagAnswer answer = rag.answer("What is the rate limit on the Atlas Forge platform API?", List.of());
        assertThat(answer.answer()).contains("120 requests per minute");
        assertThat(answer.citations().get(0).documentName()).contains("platform-api");
    }

    @Test
    void onCallQuestionCitesTheHandbook() {
        RagAnswer answer = rag.answer(
                "How quickly must the primary on-call acknowledge a Sev-1 incident?",
                List.of());
        assertThat(answer.answer()).contains("10 minutes");
        assertThat(answer.citations().get(0).documentName()).contains("engineering-handbook");
    }

    @Test
    void emptyLibraryDoesNotInventAnAnswer() {
        DocMindProperties properties = new DocMindProperties();
        RagService empty = new RagService(
                new RetrievalService(new InMemoryVectorStore(new DeterministicHashEmbeddingModel(384, null)),
                        new HybridRanker(), properties),
                () -> 0,
                new CitationFormatter(),
                new ExtractiveAnswerer(),
                new AiRuntime("test", "deterministic-hash", "fnv-hash-384", "extractive", false, 384, null),
                properties,
                null);
        RagAnswer answer = empty.answer("How many leave days?", List.of());
        assertThat(answer.answer()).contains("No documents are indexed");
        assertThat(answer.citations()).isEmpty();
    }
}
