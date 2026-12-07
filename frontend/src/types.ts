export type Meta = {
  mode: string;
  embedding: string;
  embeddingModel: string;
  chat: string;
  generative: boolean;
  dimensions: number;
  notice?: string;
};

export type StoredDocument = {
  id: string;
  name: string;
  mediaType: string;
  byteSize: number;
  chunkCount: number;
  sha256: string;
  createdAt: string;
};

export type Citation = {
  number: number;
  documentId: string;
  documentName: string;
  chunkIndex: number;
  page?: number | null;
  snippet: string;
  text: string;
  score: number;
};

export type ChatMessage = {
  id: string;
  role: "user" | "assistant";
  content: string;
  citations?: Citation[];
  pending?: boolean;
  error?: boolean;
};

export type HistoryTurn = {
  role: "user" | "assistant";
  content: string;
};

export type RagAnswer = {
  answer: string;
  generative: boolean;
  mode: string;
  embedding: string;
  citations: Citation[];
};
