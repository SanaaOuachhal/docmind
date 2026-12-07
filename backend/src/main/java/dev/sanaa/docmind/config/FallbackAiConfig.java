package dev.sanaa.docmind.config;

import dev.sanaa.docmind.embedding.DeterministicHashEmbeddingModel;
import dev.sanaa.docmind.embedding.OnnxEmbeddingModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.transformers.TransformersEmbeddingModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@Configuration
@Profile("fallback")
public class FallbackAiConfig {

    private static final Logger log = LoggerFactory.getLogger(FallbackAiConfig.class);

    @Bean
    EmbeddingModel embeddingModel(DocMindProperties properties) {
        try {
            return loadOnnx(properties);
        } catch (Exception exception) {
            log.warn("Local ONNX embeddings are unavailable ({}); using deterministic hash embeddings.", exception.toString());
            String notice = "ONNX embeddings could not be loaded (" + exception.getClass().getSimpleName()
                    + ": " + exception.getMessage()
                    + "). Retrieval is using deterministic hash embeddings, and answers stay extractive.";
            return new DeterministicHashEmbeddingModel(properties.getEmbeddingDimensions(), notice);
        }
    }

    private static EmbeddingModel loadOnnx(DocMindProperties properties) throws Exception {
        String cache = properties.resolvedModelCache();
        Files.createDirectories(Path.of(cache));
        System.setProperty("DJL_CACHE_DIR", cache);
        System.setProperty("ENGINE_CACHE_DIR", cache);

        TransformersEmbeddingModel model = new TransformersEmbeddingModel();
        model.setResourceCacheDirectory(cache);
        model.setTokenizerOptions(Map.of(
                "padding", "true",
                "truncation", "true",
                "modelMaxLength", "256",
                "maxLength", "256"
        ));
        log.info("Loading local ONNX embedding model all-MiniLM-L6-v2 into {}", cache);
        model.afterPropertiesSet();
        float[] probe = model.embed("docmind");
        if (probe.length != 384) {
            throw new IllegalStateException("Expected 384 dimensions from all-MiniLM-L6-v2 but got " + probe.length);
        }
        log.info("ONNX embedding model is ready.");
        return new OnnxEmbeddingModel(model);
    }
}
