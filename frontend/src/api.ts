import type { HistoryTurn, Meta, RagAnswer, StoredDocument, Citation } from "./types";

async function errorOf(response: Response): Promise<Error> {
  try {
    const body = (await response.json()) as { message?: string };
    return new Error(body.message ?? `Request failed (${response.status})`);
  } catch {
    return new Error(`Request failed (${response.status})`);
  }
}

export async function getMeta(): Promise<Meta> {
  const response = await fetch("/api/meta");
  if (!response.ok) throw await errorOf(response);
  return response.json();
}

export async function listDocuments(): Promise<StoredDocument[]> {
  const response = await fetch("/api/documents");
  if (!response.ok) throw await errorOf(response);
  return response.json();
}

export async function uploadDocument(file: File): Promise<StoredDocument> {
  const body = new FormData();
  body.append("file", file);
  const response = await fetch("/api/documents", { method: "POST", body });
  if (!response.ok) throw await errorOf(response);
  return response.json();
}

export async function loadSamples(): Promise<{ loaded: StoredDocument[]; skipped: StoredDocument[] }> {
  const response = await fetch("/api/documents/samples", { method: "POST" });
  if (!response.ok) throw await errorOf(response);
  return response.json();
}

export async function deleteDocument(id: string): Promise<void> {
  const response = await fetch(`/api/documents/${id}`, { method: "DELETE" });
  if (!response.ok) throw await errorOf(response);
}

export type StreamEvent =
  | { type: "token"; text: string }
  | { type: "sources"; citations: Citation[] }
  | { type: "done"; answer: RagAnswer }
  | { type: "error"; message: string };

export async function streamChat(
  message: string,
  history: HistoryTurn[],
  onEvent: (event: StreamEvent) => void,
): Promise<void> {
  const response = await fetch("/api/chat/stream", {
    method: "POST",
    headers: { "Content-Type": "application/json", Accept: "text/event-stream" },
    body: JSON.stringify({ message, history }),
  });
  if (!response.ok) throw await errorOf(response);
  if (!response.body) throw new Error("Streaming is not available in this browser.");

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";
  while (true) {
    const { value, done } = await reader.read();
    if (done) break;
    buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, "\n");
    let splitAt = buffer.indexOf("\n\n");
    while (splitAt >= 0) {
      const raw = buffer.slice(0, splitAt);
      buffer = buffer.slice(splitAt + 2);
      const parsed = parseEvent(raw);
      if (parsed) onEvent(parsed);
      splitAt = buffer.indexOf("\n\n");
    }
  }
}

function parseEvent(raw: string): StreamEvent | null {
  let event = "message";
  const dataLines: string[] = [];
  for (const line of raw.split("\n")) {
    if (line.startsWith("event:")) event = line.slice(6).trim();
    else if (line.startsWith("data:")) dataLines.push(line.slice(5).trim());
  }
  if (dataLines.length === 0) return null;
  const data = JSON.parse(dataLines.join("\n")) as {
    text?: string;
    citations?: Citation[];
    message?: string;
    answer?: string;
  };
  if (event === "token") return { type: "token", text: data.text ?? "" };
  if (event === "sources") return { type: "sources", citations: data.citations ?? [] };
  if (event === "done") return { type: "done", answer: data as RagAnswer };
  if (event === "error") return { type: "error", message: data.message ?? "Something went wrong." };
  return null;
}
