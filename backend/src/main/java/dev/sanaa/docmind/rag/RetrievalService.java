package dev.sanaa.docmind.rag;

import dev.sanaa.docmind.config.DocMindProperties;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RetrievalService {

    private final VectorStore vectorStore;
    private final HybridRanker ranker;
    private final DocMindProperties properties;

    public RetrievalService(VectorStore vectorStore, HybridRanker ranker, DocMindProperties properties) {
        this.vectorStore = vectorStore;
        this.ranker = ranker;
        this.properties = properties;
    }

    public List<RankedDocument> retrieve(String query) {
        int candidateK = Math.max(properties.getRetrieval().getCandidateK(), properties.getRetrieval().getTopK());
        List<Document> hits = search(query, candidateK, properties.getRetrieval().getSimilarityThreshold());
        if (hits.isEmpty() && properties.getRetrieval().getSimilarityThreshold() > 0) {
            hits = search(query, candidateK, 0.0);
        }
        List<RankedDocument> ranked = new ArrayList<>(ranker.rerank(query, hits, properties.getRetrieval().getTopK()));
        if (ranked.size() > 1) {
            List<RankedDocument> strong = ranked.stream().filter(item -> item.score() >= 0.4).toList();
            if (!strong.isEmpty()) {
                ranked = strong;
            }
        }
        return ranked;
    }

    private List<Document> search(String query, int topK, double similarityThreshold) {
        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(topK)
                .similarityThreshold(similarityThreshold)
                .build();
        List<Document> hits = vectorStore.similaritySearch(request);
        return hits == null ? List.of() : hits;
    }
}
