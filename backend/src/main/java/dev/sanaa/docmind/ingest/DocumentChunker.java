package dev.sanaa.docmind.ingest;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DocumentChunker {

    public List<TextChunk> chunk(String raw, Integer page, int maxChars, int overlapChars) {
        if (maxChars < 40) {
            throw new IllegalArgumentException("maxChars must be at least 40");
        }
        String text = raw == null ? "" : raw.replace("\r\n", "\n").replace('\r', '\n').trim();
        if (text.isEmpty()) {
            return List.of();
        }

        List<String> sentences = splitSentences(text);
        List<TextChunk> chunks = new ArrayList<>();
        int start = 0;
        while (start < sentences.size()) {
            String sentence = sentences.get(start);
            if (sentence.length() > maxChars) {
                for (String part : hardWrap(sentence, maxChars, overlapChars)) {
                    chunks.add(new TextChunk(part, page));
                }
                start++;
                continue;
            }

            int end = start;
            int length = 0;
            while (end < sentences.size()) {
                String next = sentences.get(end);
                if (next.length() > maxChars) {
                    break;
                }
                int extra = next.length() + (length == 0 ? 0 : 1);
                if (length > 0 && length + extra > maxChars) {
                    break;
                }
                length += extra;
                end++;
            }
            if (end == start) {
                start++;
                continue;
            }

            String joined = String.join(" ", sentences.subList(start, end));
            chunks.add(new TextChunk(joined, page));
            if (end >= sentences.size()) {
                break;
            }

            int newStart = end;
            int overlap = 0;
            while (newStart > start + 1 && overlap < overlapChars) {
                newStart--;
                overlap += sentences.get(newStart).length() + 1;
            }
            if (newStart <= start) {
                newStart = start + 1;
            }
            start = newStart;
        }
        return chunks;
    }

    private static List<String> splitSentences(String text) {
        String[] parts = text.split("(?<=[.!?])\\s+|\\n+");
        List<String> sentences = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part.trim().replaceAll("[ \\t]{2,}", " ");
            if (!trimmed.isEmpty()) {
                sentences.add(trimmed);
            }
        }
        return sentences;
    }

    private static List<String> hardWrap(String sentence, int maxChars, int overlapChars) {
        int step = Math.max(1, maxChars - Math.max(0, overlapChars));
        List<String> parts = new ArrayList<>();
        for (int index = 0; index < sentence.length(); index += step) {
            int end = Math.min(sentence.length(), index + maxChars);
            String part = sentence.substring(index, end).trim();
            if (!part.isBlank()) {
                parts.add(part);
            }
            if (end == sentence.length()) {
                break;
            }
        }
        return parts;
    }
}
