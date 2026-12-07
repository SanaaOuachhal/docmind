package dev.sanaa.docmind.rag;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record Citation(
        int number,
        String documentId,
        String documentName,
        int chunkIndex,
        Integer page,
        String snippet,
        String text,
        double score
) {
}
