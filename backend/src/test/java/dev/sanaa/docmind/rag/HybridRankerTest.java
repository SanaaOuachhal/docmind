package dev.sanaa.docmind.rag;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class HybridRankerTest {

    private final HybridRanker ranker = new HybridRanker();

    @Test
    void lexicalOverlapBreaksATieInVectorScore() {
        Document leave = Document.builder()
                .id("leave")
                .text("Full-time employees receive 25 working days of paid annual leave per calendar year.")
                .metadata(Map.of("documentName", "hr"))
                .score(0.4)
                .build();
        Document rate = Document.builder()
                .id("rate")
                .text("Each access token may send 120 requests per minute, with a burst allowance.")
                .metadata(Map.of("documentName", "api"))
                .score(0.4)
                .build();

        var ranked = ranker.rerank(
                "How many days of paid annual leave do full-time employees receive?",
                List.of(rate, leave),
                2);

        assertThat(ranked).hasSize(2);
        assertThat(ranked.get(0).document().getId()).isEqualTo("leave");
        assertThat(ranked.get(0).score()).isGreaterThan(ranked.get(1).score());
    }
}
