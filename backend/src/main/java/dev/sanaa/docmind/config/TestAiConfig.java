package dev.sanaa.docmind.config;

import dev.sanaa.docmind.embedding.DeterministicHashEmbeddingModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("test")
public class TestAiConfig {

    @Bean
    EmbeddingModel embeddingModel(DocMindProperties properties) {
        return new DeterministicHashEmbeddingModel(properties.getEmbeddingDimensions(), null);
    }
}
