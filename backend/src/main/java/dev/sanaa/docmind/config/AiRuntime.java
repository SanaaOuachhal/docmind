package dev.sanaa.docmind.config;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AiRuntime(
        String mode,
        String embedding,
        String embeddingModel,
        String chat,
        boolean generative,
        int dimensions,
        String notice
) {
}
