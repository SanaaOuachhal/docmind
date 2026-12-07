package dev.sanaa.docmind.config;

import dev.sanaa.docmind.embedding.DescribedEmbedding;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.util.Arrays;
import java.util.List;

@Configuration
public class AiRuntimeConfig {

    @Bean
    AiRuntime aiRuntime(Environment environment, DocMindProperties properties, EmbeddingModel embeddingModel,
                        ObjectProvider<ChatModel> chatModels) {
        String mode = activeMode(environment, properties);
        DescribedEmbedding described = embeddingModel instanceof DescribedEmbedding value ? value : null;
        boolean generative = "ollama".equals(mode) || "openai".equals(mode);
        ChatModel chatModel = chatModels.getIfAvailable();
        String chat = generative && chatModel != null ? chatModel.getClass().getSimpleName() : "extractive";
        String embedding = described == null ? embeddingModel.getClass().getSimpleName() : described.provider();
        String embeddingModelName = described == null ? "configured" : described.modelName();
        String notice = described == null ? null : described.notice();
        return new AiRuntime(mode, embedding, embeddingModelName, chat, generative,
                properties.getEmbeddingDimensions(), notice);
    }

    @Bean
    ApplicationRunner openAiKeyCheck(Environment environment) {
        return args -> {
            if (!Arrays.asList(environment.getActiveProfiles()).contains("openai")) {
                return;
            }
            String key = environment.getProperty("spring.ai.openai.api-key", "");
            if (key.isBlank() || "not-set".equals(key)) {
                throw new IllegalStateException("OPENAI_API_KEY is required when DOCMIND_AI_MODE=openai.");
            }
        };
    }

    private static String activeMode(Environment environment, DocMindProperties properties) {
        return Arrays.stream(environment.getActiveProfiles())
                .filter(profile -> List.of("fallback", "ollama", "openai", "test").contains(profile))
                .findFirst()
                .orElse(properties.getMode());
    }
}
