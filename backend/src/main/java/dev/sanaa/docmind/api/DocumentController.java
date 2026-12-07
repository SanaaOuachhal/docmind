package dev.sanaa.docmind.api;

import dev.sanaa.docmind.ingest.DocumentIngestService;
import dev.sanaa.docmind.ingest.IngestOutcome;
import dev.sanaa.docmind.ingest.SampleDocumentLoader;
import dev.sanaa.docmind.ingest.SampleLoadResult;
import dev.sanaa.docmind.ingest.StoredDocument;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
@Tag(name = "Documents")
public class DocumentController {

    private final DocumentIngestService ingestService;
    private final SampleDocumentLoader samples;

    public DocumentController(DocumentIngestService ingestService, SampleDocumentLoader samples) {
        this.ingestService = ingestService;
        this.samples = samples;
    }

    @GetMapping
    @Operation(summary = "List indexed documents")
    public List<StoredDocument> list() {
        return ingestService.list();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a PDF, Markdown, or text file and index it")
    public StoredDocument upload(@RequestPart("file") MultipartFile file) throws IOException {
        IngestOutcome outcome = ingestService.ingest(file.getOriginalFilename(), file.getContentType(), file.getBytes());
        return outcome.document();
    }

    @PostMapping("/samples")
    @Operation(summary = "Index the bundled Atlas Forge sample documents")
    public SampleLoadResult loadSamples() {
        return samples.load();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a document and its vectors")
    public void delete(@PathVariable UUID id) {
        ingestService.delete(id);
    }
}
