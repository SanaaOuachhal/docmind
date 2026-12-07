package dev.sanaa.docmind.rag;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RagAnswer(
        String answer,
        boolean generative,
        String mode,
        String embedding,
        List<Citation> citations
) {
}
