package dev.sanaa.docmind.embedding;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DeterministicHashEmbeddingModelTest {

    private final DeterministicHashEmbeddingModel model = new DeterministicHashEmbeddingModel(384, null);

    @Test
    void identicalTextIsCloserThanUnrelatedText() {
        float[] leave = model.embed("Full-time employees receive 25 working days of paid annual leave.");
        float[] same = model.embed("Full-time employees receive 25 working days of paid annual leave.");
        float[] other = model.embed("Webhooks are signed with HMAC-SHA256.");

        assertThat(leave).hasSize(384);
        assertThat(DeterministicHashEmbeddingModel.cosine(leave, same)).isGreaterThan(0.99);
        assertThat(DeterministicHashEmbeddingModel.cosine(leave, same))
                .isGreaterThan(DeterministicHashEmbeddingModel.cosine(leave, other));
    }

    @Test
    void vectorsAreNormalised() {
        float[] vector = model.embed("Atlas Forge ships on Tuesday and Thursday.");
        double norm = 0;
        for (float value : vector) {
            norm += value * value;
        }
        assertThat(Math.sqrt(norm)).isBetween(0.99, 1.01);
    }
}
