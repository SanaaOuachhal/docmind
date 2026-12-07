export type CitationLabel = {
  number: number;
  documentName: string;
  chunkIndex: number;
  page?: number | null;
};

export function citationLabel(citation: CitationLabel): string {
  const where = citation.page != null ? `p. ${citation.page}` : `chunk ${citation.chunkIndex + 1}`;
  return `[${citation.number}] ${citation.documentName} · ${where}`;
}

export function fileKind(name: string, mediaType: string): "PDF" | "MD" | "TXT" {
  const lower = name.toLowerCase();
  const type = mediaType.toLowerCase();
  if (lower.endsWith(".pdf") || type.includes("pdf")) return "PDF";
  if (lower.endsWith(".md") || lower.endsWith(".markdown") || type.includes("markdown")) return "MD";
  return "TXT";
}

export function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export function modeLabel(meta: { mode: string; embedding: string; generative: boolean; chat: string }): string {
  if (meta.generative) return `${meta.mode} · ${meta.chat}`;
  if (meta.embedding === "transformers") return "Local ONNX · extractive";
  if (meta.embedding === "deterministic-hash") return "Offline hash · extractive";
  return `${meta.mode} · extractive`;
}
