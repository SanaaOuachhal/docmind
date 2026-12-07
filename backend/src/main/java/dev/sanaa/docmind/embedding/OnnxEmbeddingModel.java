package dev.sanaa.docmind.embedding;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.transformers.TransformersEmbeddingModel;

public final class OnnxEmbeddingModel implements EmbeddingModel, DescribedEmbedding {

    private final TransformersEmbeddingModel delegate;

    public OnnxEmbeddingModel(TransformersEmbeddingModel delegate) {
        this.delegate = delegate;
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        return delegate.call(request);
    }

    @Override
    public float[] embed(Document document) {
        return delegate.embed(document);
    }

    @Override
    public int dimensions() {
        return 384;
    }

    @Override
    public String provider() {
        return "transformers";
    }

    @Override
    public String modelName() {
        return "all-MiniLM-L6-v2";
    }

    @Override
    public String notice() {
        return null;
    }
}
