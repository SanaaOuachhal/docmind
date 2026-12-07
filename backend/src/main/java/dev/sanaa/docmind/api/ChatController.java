package dev.sanaa.docmind.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.sanaa.docmind.rag.ChatTurn;
import dev.sanaa.docmind.rag.RagAnswer;
import dev.sanaa.docmind.rag.RagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@RequestMapping("/api/chat")
@Tag(name = "Chat")
public class ChatController {

    private final RagService ragService;
    private final ObjectMapper objectMapper;
    private final ExecutorService executor = Executors.newFixedThreadPool(8, runnable -> {
        Thread thread = new Thread(runnable, "docmind-sse");
        thread.setDaemon(true);
        return thread;
    });

    public ChatController(RagService ragService, ObjectMapper objectMapper) {
        this.ragService = ragService;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    @Operation(summary = "Answer a question from the indexed documents, with citations")
    public RagAnswer chat(@Valid @RequestBody ChatRequest request) {
        return ragService.answer(request.message(), request.history());
    }

    @PostMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Stream an answer as server-sent events (token, sources, done)")
    public SseEmitter stream(@Valid @RequestBody ChatRequest request) {
        SseEmitter emitter = new SseEmitter(300_000L);
        executor.execute(() -> {
            try {
                RagAnswer answer = ragService.stream(request.message(), request.history(), text ->
                        send(emitter, "token", Map.of("text", text)));
                send(emitter, "sources", Map.of("citations", answer.citations()));
                send(emitter, "done", answer);
                emitter.complete();
            } catch (Exception exception) {
                try {
                    String message = exception instanceof DocMindException docMindException
                            ? docMindException.getMessage()
                            : "The answer could not be completed.";
                    send(emitter, "error", Map.of("message", message));
                    emitter.complete();
                } catch (Exception ignored) {
                    emitter.completeWithError(exception);
                }
            }
        });
        return emitter;
    }

    private void send(SseEmitter emitter, String event, Object payload) throws IOException {
        emitter.send(SseEmitter.event().name(event).data(objectMapper.writeValueAsString(payload)));
    }

    public record ChatRequest(
            @NotBlank @Size(max = 4000) String message,
            @Valid @Size(max = 12) List<ChatTurn> history
    ) {
    }
}
