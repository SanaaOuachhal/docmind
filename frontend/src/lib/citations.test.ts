import { describe, expect, it } from "vitest";
import { citationLabel, fileKind, formatBytes, modeLabel } from "./citations";

describe("citationLabel", () => {
  it("prints a one-based chunk when the passage has no page", () => {
    expect(citationLabel({
      number: 1,
      documentName: "atlas-forge-hr-policy.md",
      chunkIndex: 0,
    })).toBe("[1] atlas-forge-hr-policy.md · chunk 1");
  });

  it("prints the page when the reader found one", () => {
    expect(citationLabel({
      number: 2,
      documentName: "handbook.pdf",
      chunkIndex: 3,
      page: 7,
    })).toBe("[2] handbook.pdf · p. 7");
  });
});

describe("fileKind", () => {
  it("detects pdf, markdown, and text", () => {
    expect(fileKind("policy.pdf", "application/pdf")).toBe("PDF");
    expect(fileKind("notes.md", "text/markdown")).toBe("MD");
    expect(fileKind("notes.txt", "text/plain")).toBe("TXT");
  });
});

describe("formatBytes", () => {
  it("formats bytes and kilobytes", () => {
    expect(formatBytes(800)).toBe("800 B");
    expect(formatBytes(2048)).toBe("2 KB");
  });
});

describe("modeLabel", () => {
  it("describes the no-key modes", () => {
    expect(modeLabel({ mode: "fallback", embedding: "transformers", generative: false, chat: "extractive" }))
      .toBe("Local ONNX · extractive");
    expect(modeLabel({ mode: "fallback", embedding: "deterministic-hash", generative: false, chat: "extractive" }))
      .toBe("Offline hash · extractive");
    expect(modeLabel({ mode: "ollama", embedding: "ollama", generative: true, chat: "OllamaChatModel" }))
      .toBe("ollama · OllamaChatModel");
  });
});
