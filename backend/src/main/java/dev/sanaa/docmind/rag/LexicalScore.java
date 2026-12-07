package dev.sanaa.docmind.rag;

import dev.sanaa.docmind.embedding.TextSignals;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LexicalScore {

    private LexicalScore() {
    }

    public static Map<String, Double> idf(List<String> documents) {
        int count = Math.max(documents.size(), 1);
        Map<String, Integer> documentFrequency = new HashMap<>();
        for (String document : documents) {
            for (String token : new HashSet<>(TextSignals.tokens(document))) {
                documentFrequency.merge(token, 1, Integer::sum);
            }
        }
        Map<String, Double> weights = new HashMap<>();
        for (Map.Entry<String, Integer> entry : documentFrequency.entrySet()) {
            double weight = Math.log((count + 1.0) / (entry.getValue() + 1.0)) + 1.0;
            weights.put(entry.getKey(), weight);
        }
        return weights;
    }

    public static double overlap(String query, String text, Map<String, Double> idf) {
        Set<String> queryTokens = new HashSet<>(TextSignals.tokens(query));
        if (queryTokens.isEmpty()) {
            return 0;
        }
        Set<String> terms = new HashSet<>(TextSignals.tokens(text));
        double hit = 0;
        double total = 0;
        for (String token : queryTokens) {
            double weight = idf.getOrDefault(token, 1.0);
            total += weight;
            if (terms.contains(token)) {
                hit += weight;
            }
        }
        return total == 0 ? 0 : hit / total;
    }
}
