package dev.sanaa.docmind.ingest;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentChunkerTest {

    private final DocumentChunker chunker = new DocumentChunker();

    @Test
    void blankTextProducesNoChunks() {
        assertThat(chunker.chunk("  \n\t", null, 700, 120)).isEmpty();
        assertThat(chunker.chunk(null, 1, 700, 120)).isEmpty();
    }

    @Test
    void shortTextStaysOneChunkAndKeepsThePage() {
        var chunks = chunker.chunk("Full-time employees receive 25 working days.", 4, 700, 120);
        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).text()).contains("25 working days");
        assertThat(chunks.get(0).page()).isEqualTo(4);
    }

    @Test
    void overlapCarriesThePreviousSentenceForward() {
        String first = "Alpha policy sentence about leave.";
        String second = "Beta policy sentence about holidays.";
        String third = "Gamma policy sentence about remote work.";
        String fourth = "Delta policy sentence about the learning budget.";
        String text = String.join(" ", first, second, third, fourth);

        var chunks = chunker.chunk(text, null, 80, 50);

        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks.get(0).text()).contains(first);
        assertThat(chunks.get(1).text()).startsWith(second);
        assertThat(chunks).allSatisfy(chunk -> assertThat(chunk.text().length()).isLessThanOrEqualTo(80));
    }

    @Test
    void oversizedSentenceIsHardWrapped() {
        String sentence = "A".repeat(250);
        var chunks = chunker.chunk(sentence, 3, 100, 10);
        assertThat(chunks.size()).isGreaterThan(1);
        assertThat(chunks).allSatisfy(chunk -> {
            assertThat(chunk.text().length()).isLessThanOrEqualTo(100);
            assertThat(chunk.page()).isEqualTo(3);
        });
    }
}
