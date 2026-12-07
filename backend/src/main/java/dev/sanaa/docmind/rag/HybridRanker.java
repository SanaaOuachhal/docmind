package dev.sanaa.docmind.rag;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Component
public class HybridRanker {

    private static final double VECTOR_WEIGHT = 0.45;
    private static final double LEXICAL_WEIGHT = 0.55;

    public List<RankedDocument> rerank(String query, List<Document> candidates, int topK) {
        if (candidates.isEmpty() || topK <= 0) {
            return List.of();
        }
        List<String> texts = candidates.stream().map(Document::getText).toList();
        Map<String, Double> idf = LexicalScore.idf(texts);
        return candidates.stream()
                .map(document -> new RankedDocument(document, combined(query, document, idf)))
                .sorted(Comparator.comparingDouble(RankedDocument::score).reversed())
                .limit(topK)
                .toList();
    }

    private static double combined(String query, Document document, Map<String, Double> idf) {
        double vector = document.getScore() == null ? 0 : document.getScore();
        vector = Math.max(0, Math.min(1, vector));
        double lexical = LexicalScore.overlap(query, document.getText(), idf);
        return VECTOR_WEIGHT * vector + LEXICAL_WEIGHT * lexical;
    }
}
