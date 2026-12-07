package dev.sanaa.docmind.rag;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CitationFormatterTest {

    private final CitationFormatter formatter = new CitationFormatter();

    @Test
    void labelUsesThePageWhenThePassageHasOne() {
        Citation citation = citation(2, 4);
        assertThat(formatter.label(citation)).isEqualTo("[1] atlas-forge-hr-policy.md · p. 4");
    }

    @Test
    void labelUsesAOneBasedChunkWhenThereIsNoPage() {
        Citation citation = citation(0, null);
        assertThat(formatter.label(citation)).isEqualTo("[1] atlas-forge-hr-policy.md · chunk 1");
    }

    @Test
    void snippetCollapsesWhitespaceAndEndsOnAWord() {
        String text = "Full-time   employees\nreceive 25 working days of paid annual leave.";
        assertThat(formatter.snippet(text, 80)).isEqualTo(
                "Full-time employees receive 25 working days of paid annual leave.");
        String longer = "word ".repeat(40);
        String snippet = formatter.snippet(longer, 30);
        assertThat(snippet).endsWith("…");
        assertThat(snippet.length()).isLessThanOrEqualTo(31);
        assertThat(snippet).doesNotContain("  ");
    }

    private static Citation citation(int chunkIndex, Integer page) {
        return new Citation(1, "doc", "atlas-forge-hr-policy.md", chunkIndex, page, "snippet", "text", 0.5);
    }
}
