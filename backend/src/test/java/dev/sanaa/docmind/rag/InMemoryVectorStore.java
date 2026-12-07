package dev.sanaa.docmind.rag;

import dev.sanaa.docmind.embedding.DeterministicHashEmbeddingModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class InMemoryVectorStore implements VectorStore {

    private final EmbeddingModel embeddingModel;
    private final Map<String, Document> documents = new LinkedHashMap<>();
    private final Map<String, float[]> vectors = new HashMap<>();

    InMemoryVectorStore(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    @Override
    public void add(List<Document> documentsToAdd) {
        for (Document document : documentsToAdd) {
            documents.put(document.getId(), document);
            vectors.put(document.getId(), embeddingModel.embed(document));
        }
    }

    @Override
    public void delete(List<String> idList) {
        for (String id : idList) {
            documents.remove(id);
            vectors.remove(id);
        }
    }

    @Override
    public void delete(Filter.Expression filterExpression) {
        throw new UnsupportedOperationException("filter delete is not used in this store");
    }

    @Override
    public List<Document> similaritySearch(SearchRequest request) {
        float[] query = embeddingModel.embed(request.getQuery());
        return documents.values().stream()
                .map(document -> Document.builder()
                        .id(document.getId())
                        .text(document.getText())
                        .metadata(new HashMap<>(document.getMetadata()))
                        .score(DeterministicHashEmbeddingModel.cosine(query, vectors.get(document.getId())))
                        .build())
                .filter(document -> document.getScore() >= request.getSimilarityThreshold())
                .sorted(Comparator.comparing(Document::getScore).reversed())
                .limit(request.getTopK())
                .toList();
    }
}
