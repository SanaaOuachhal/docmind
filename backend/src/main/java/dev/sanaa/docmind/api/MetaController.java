package dev.sanaa.docmind.api;

import dev.sanaa.docmind.config.AiRuntime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/meta")
@Tag(name = "Meta")
public class MetaController {

    private final AiRuntime runtime;

    public MetaController(AiRuntime runtime) {
        this.runtime = runtime;
    }

    @GetMapping
    @Operation(summary = "Active AI mode, embedding model, and whether answers are generated")
    public AiRuntime meta() {
        return runtime;
    }
}
