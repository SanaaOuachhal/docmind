package dev.sanaa.docmind.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties(prefix = "docmind")
public class DocMindProperties {

    private String mode = "fallback";
    private int embeddingDimensions = 384;
    private String modelCache = "";
    private final Retrieval retrieval = new Retrieval();
    private final Chunk chunk = new Chunk();
    private final Stream stream = new Stream();

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public int getEmbeddingDimensions() {
        return embeddingDimensions;
    }

    public void setEmbeddingDimensions(int embeddingDimensions) {
        this.embeddingDimensions = embeddingDimensions;
    }

    public String getModelCache() {
        return modelCache;
    }

    public void setModelCache(String modelCache) {
        this.modelCache = modelCache;
    }

    public String resolvedModelCache() {
        if (modelCache != null && !modelCache.isBlank()) {
            return modelCache;
        }
        return Path.of(System.getProperty("user.home"), ".docmind", "models").toString();
    }

    public Retrieval getRetrieval() {
        return retrieval;
    }

    public Chunk getChunk() {
        return chunk;
    }

    public Stream getStream() {
        return stream;
    }

    public static class Retrieval {
        private int topK = 4;
        private int candidateK = 16;
        private double similarityThreshold = 0.0;

        public int getTopK() {
            return topK;
        }

        public void setTopK(int topK) {
            this.topK = topK;
        }

        public int getCandidateK() {
            return candidateK;
        }

        public void setCandidateK(int candidateK) {
            this.candidateK = candidateK;
        }

        public double getSimilarityThreshold() {
            return similarityThreshold;
        }

        public void setSimilarityThreshold(double similarityThreshold) {
            this.similarityThreshold = similarityThreshold;
        }
    }

    public static class Chunk {
        private int maxChars = 700;
        private int overlap = 120;

        public int getMaxChars() {
            return maxChars;
        }

        public void setMaxChars(int maxChars) {
            this.maxChars = maxChars;
        }

        public int getOverlap() {
            return overlap;
        }

        public void setOverlap(int overlap) {
            this.overlap = overlap;
        }
    }

    public static class Stream {
        private int delayMs = 16;

        public int getDelayMs() {
            return delayMs;
        }

        public void setDelayMs(int delayMs) {
            this.delayMs = delayMs;
        }
    }
}
