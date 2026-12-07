package dev.sanaa.docmind.embedding;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * Offline embedding that needs no model download. Tokens and token pairs are hashed
 * into a fixed non-negative vector and L2-normalised. Shared tokens raise cosine
 * similarity, which is enough for the sample questions and weaker on paraphrases
 * than the ONNX model.
 */
public final class DeterministicHashEmbeddingModel implements EmbeddingModel, DescribedEmbedding {

    private final int dimensions;
    private final String notice;

    public DeterministicHashEmbeddingModel(int dimensions, String notice) {
        if (dimensions < 32) {
            throw new IllegalArgumentException("dimensions must be at least 32");
        }
        this.dimensions = dimensions;
        this.notice = notice;
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<String> inputs = request.getInstructions();
        List<Embedding> embeddings = new ArrayList<>(inputs.size());
        for (int i = 0; i < inputs.size(); i++) {
            embeddings.add(new Embedding(vector(inputs.get(i)), i));
        }
        return new EmbeddingResponse(embeddings);
    }

    @Override
    public float[] embed(Document document) {
        return embed(document.getText());
    }

    @Override
    public int dimensions() {
        return dimensions;
    }

    @Override
    public String provider() {
        return "deterministic-hash";
    }

    @Override
    public String modelName() {
        return "fnv-hash-" + dimensions;
    }

    @Override
    public String notice() {
        return notice;
    }

    float[] vector(String text) {
        float[] values = new float[dimensions];
        List<String> tokens = TextSignals.tokens(text);
        for (int i = 0; i < tokens.size(); i++) {
            add(values, tokens.get(i), 1.0f);
            if (i + 1 < tokens.size()) {
                add(values, tokens.get(i) + "_" + tokens.get(i + 1), 1.5f);
            }
        }
        normalize(values);
        return values;
    }

    private void add(float[] values, String feature, float weight) {
        int hash = fnv(feature);
        int index = Math.floorMod(hash, values.length);
        values[index] += weight;
    }

    private static void normalize(float[] values) {
        double sum = 0;
        for (float value : values) {
            sum += value * value;
        }
        if (sum == 0) {
            return;
        }
        float norm = (float) Math.sqrt(sum);
        for (int i = 0; i < values.length; i++) {
            values[i] /= norm;
        }
    }

    static int fnv(String value) {
        int hash = 0x811c9dc5;
        for (int i = 0; i < value.length(); i++) {
            hash ^= value.charAt(i);
            hash *= 0x01000193;
        }
        return hash;
    }

    public static double cosine(float[] left, float[] right) {
        double dot = 0;
        double leftNorm = 0;
        double rightNorm = 0;
        int length = Math.min(left.length, right.length);
        for (int i = 0; i < length; i++) {
            dot += left[i] * right[i];
            leftNorm += left[i] * left[i];
            rightNorm += right[i] * right[i];
        }
        if (leftNorm == 0 || rightNorm == 0) {
            return 0;
        }
        return dot / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }
}
