package dev.sanaa.docmind.rag;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class ExtractiveAnswerer {

    public String compose(String question, List<Citation> citations) {
        if (citations.isEmpty()) {
            return "I couldn't find a matching passage in the indexed documents.";
        }
        List<String> texts = citations.stream().map(Citation::text).toList();
        Map<String, Double> idf = LexicalScore.idf(texts);
        boolean wantsNumber = question.toLowerCase(Locale.ROOT).matches(".*\\bhow (many|much|long)\\b.*");

        record Pick(int citation, String sentence, double score, int order) {
        }

        List<Pick> picks = new ArrayList<>();
        int order = 0;
        for (Citation citation : citations) {
            for (String sentence : sentences(citation.text())) {
                double score = LexicalScore.overlap(question, sentence, idf);
                if (wantsNumber && sentence.chars().anyMatch(Character::isDigit)) {
                    score += 0.18;
                }
                picks.add(new Pick(citation.number(), sentence, score, order++));
            }
        }
        picks.sort(Comparator.comparingDouble(Pick::score).reversed());

        List<Pick> chosen = new ArrayList<>();
        double best = picks.isEmpty() ? 0 : picks.get(0).score();
        for (Pick pick : picks) {
            if (!chosen.isEmpty() && (pick.score() <= 0 || pick.score() < best * 0.72)) {
                break;
            }
            boolean duplicate = chosen.stream().anyMatch(existing -> existing.sentence().equals(pick.sentence()));
            if (duplicate) {
                continue;
            }
            chosen.add(pick);
            if (chosen.size() == 2) {
                break;
            }
        }
        if (chosen.isEmpty() || chosen.get(0).score() <= 0) {
            String lead = citations.get(0).text().replaceAll("\\s+", " ").trim();
            if (lead.length() > 320) {
                lead = lead.substring(0, 320).trim() + "…";
            }
            return "I could not match that closely. The nearest passage is: " + lead + " [1]";
        }

        chosen.sort(Comparator.comparingInt(Pick::order));
        StringBuilder answer = new StringBuilder();
        for (Pick pick : chosen) {
            if (!answer.isEmpty()) {
                answer.append(' ');
            }
            String sentence = pick.sentence().strip();
            if (!sentence.endsWith(".") && !sentence.endsWith("!") && !sentence.endsWith("?")) {
                sentence = sentence + ".";
            }
            answer.append(sentence);
            String marker = "[" + pick.citation() + "]";
            if (!sentence.contains(marker)) {
                answer.append(' ').append(marker);
            }
        }
        return answer.toString();
    }

    static List<String> sentences(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String[] parts = text.split("(?<=[.!?])\\s+|\\n+");
        List<String> sentences = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part.trim().replaceAll("\\s+", " ");
            if (!trimmed.isEmpty()) {
                sentences.add(trimmed);
            }
        }
        return sentences;
    }
}
