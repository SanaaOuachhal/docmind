package dev.sanaa.docmind.ingest;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class SampleDocumentLoader {

    private static final List<Sample> SAMPLES = List.of(
            new Sample("samples/atlas-forge-hr-policy.md", "atlas-forge-hr-policy.md"),
            new Sample("samples/atlas-forge-platform-api.md", "atlas-forge-platform-api.md"),
            new Sample("samples/atlas-forge-engineering-handbook.md", "atlas-forge-engineering-handbook.md")
    );

    private final DocumentIngestService ingestService;

    public SampleDocumentLoader(DocumentIngestService ingestService) {
        this.ingestService = ingestService;
    }

    public SampleLoadResult load() {
        List<StoredDocument> loaded = new ArrayList<>();
        List<StoredDocument> skipped = new ArrayList<>();
        for (Sample sample : SAMPLES) {
            byte[] bytes = read(sample.classpath());
            IngestOutcome outcome = ingestService.ingest(sample.filename(), "text/markdown", bytes);
            if (outcome.skipped()) {
                skipped.add(outcome.document());
            } else {
                loaded.add(outcome.document());
            }
        }
        return new SampleLoadResult(loaded, skipped);
    }

    private static byte[] read(String classpath) {
        try {
            return new ClassPathResource(classpath).getContentAsByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException("Missing sample document " + classpath, exception);
        }
    }

    private record Sample(String classpath, String filename) {
    }
}
