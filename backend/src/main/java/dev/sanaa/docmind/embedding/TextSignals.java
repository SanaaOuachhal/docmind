package dev.sanaa.docmind.embedding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class TextSignals {

    private static final Set<String> STOP = Set.of(
            "a", "an", "the", "of", "do", "does", "did", "how", "many", "much", "long",
            "what", "when", "where", "who", "why", "is", "are", "was", "were", "be",
            "to", "in", "on", "for", "and", "or", "per", "with", "from", "by", "at",
            "that", "this", "it", "as", "if", "into", "about", "can", "each", "their"
    );

    private TextSignals() {
    }

    public static List<String> tokens(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String[] raw = text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+");
        List<String> tokens = new ArrayList<>();
        for (String token : raw) {
            if (token.length() < 2 || STOP.contains(token)) {
                continue;
            }
            tokens.add(token);
        }
        return tokens;
    }
}
