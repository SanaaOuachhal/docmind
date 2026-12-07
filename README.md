# DocMind

[![Java](https://img.shields.io/badge/Java-17-d86a32)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6db33f)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-1.1-6db33f)](https://docs.spring.io/spring-ai/reference/1.1-SNAPSHOT/index.html)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16%20%2B%20pgvector-4169e1)](https://github.com/pgvector/pgvector)
[![React](https://img.shields.io/badge/React-19-149eca)](https://react.dev/)

DocMind is a retrieval-augmented document assistant. You upload a PDF, Markdown, or text file. It chunks the text, embeds the chunks, and stores them in PostgreSQL with pgvector. A question returns an answer with the passage it came from: document name, chunk or page, and the snippet.

It is project 4 of 6 in the portfolio of **Sanaa Ouachhal**, a Casablanca-based software and DevOps engineer. The point of this one is applied AI engineering in the Java ecosystem: Spring Boot 3, Spring AI 1.1 (the Spring Boot 3 line; Spring AI 2.x tracks Boot 4), and a vector store you can run without a paid API key.

The sample library is fictional. Atlas Forge is not a real company.

## Ask the sample library

![Chat answer with a citation back to the HR policy](docs/screenshots/chat-with-citations.png)

Load the sample documents and ask how many days of paid leave a full-time employee receives. The reply quotes the policy and links the chunk. The badge in the corner is the default no-key mode: local ONNX embeddings and an extractive answer.

## RAG pipeline

```mermaid
flowchart LR
  upload["PDF, Markdown, or TXT"] --> chunk[Chunker]
  chunk --> embed[Embedding model]
  embed --> pg[("PostgreSQL + pgvector")]
  question[Question] --> retrieve[Top-k retrieval]
  pg --> retrieve
  retrieve --> rank[Hybrid ranker]
  rank --> gate{Chat model configured?}
  gate -->|Yes| llm[Spring AI ChatModel]
  gate -->|No| extract[Extractive answer]
  llm --> out["Answer + citations"]
  extract --> out
```

Hybrid ranking blends cosine similarity with inverse-document-frequency overlap, so a keyword question still lands on the right passage when the embedding is only a local hash.

Citations are built from the retrieved chunks, not parsed out of the model. The UI can always open the snippet. Generative mode is told to use the same `[1]`, `[2]` numbers.

## Modes

No paid key is required for the default mode.

| Mode | How to select it | Embeddings | Answers | Key |
| --- | --- | --- | --- | --- |
| `fallback` | default | Local ONNX `all-MiniLM-L6-v2` via Spring AI `TransformersEmbeddingModel` (384 dims). If ONNX cannot load, a deterministic hash embedding is used instead. | Extractive: the best sentences from the retrieved chunks | No |
| `ollama` | `DOCMIND_AI_MODE=ollama` or the Compose `ollama` profile | `nomic-embed-text` (768) | `qwen2.5:0.5b`, overridable | No |
| `openai` | `DOCMIND_AI_MODE=openai` | OpenAI-compatible embeddings, default `text-embedding-3-small` (1536) | OpenAI-compatible chat, default `gpt-4o-mini` | Yes |

Switching embedding models changes the vector width. Restart once with `SPRING_AI_VECTORSTORE_PGVECTOR_REMOVE_EXISTING_VECTOR_STORE_TABLE=true`, then load the documents again. Spring AI appends `/v1/...` to `OPENAI_BASE_URL`, so set the server root (`https://api.openai.com`), not a URL that already ends in `/v1`.

## Run it

### Docker Compose, no API key

```bash
docker compose up --build
```

Open http://localhost:8088 and choose **Load sample docs**. The API is on http://localhost:8080, with Swagger UI at http://localhost:8080/swagger-ui.html. The first backend start downloads the ONNX embedding model into the `modelcache` volume.

Ollama, still with no paid key:

```bash
DOCMIND_AI_MODE=ollama docker compose --profile ollama up --build
```

That profile pulls `qwen2.5:0.5b` and `nomic-embed-text`. The backend waits until the embedding model is visible, then serves generative answers. Use a fresh database or the reset flag above, because those vectors are 768-wide.

OpenAI-compatible:

```bash
DOCMIND_AI_MODE=openai OPENAI_API_KEY=sk-... docker compose up --build
```

### Local, without Docker

You need Java 17+, Maven, Node 22, and PostgreSQL 16 with `vector`, `hstore`, and `uuid-ossp`.

```bash
psql -c "CREATE USER docmind WITH PASSWORD 'docmind' SUPERUSER;"
psql -c "CREATE DATABASE docmind OWNER docmind;"
psql -d docmind -c 'CREATE EXTENSION IF NOT EXISTS vector; CREATE EXTENSION IF NOT EXISTS hstore; CREATE EXTENSION IF NOT EXISTS "uuid-ossp";'

cd backend && mvn spring-boot:run
cd frontend && npm install && npm run dev
```

The UI is at http://localhost:5173 and proxies `/api` to port 8080.

## API

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/meta` | Active mode, embedding, and whether answers are generated |
| `GET` | `/api/documents` | Library |
| `POST` | `/api/documents` | Multipart upload, field name `file` |
| `POST` | `/api/documents/samples` | Index the three bundled Atlas Forge documents |
| `DELETE` | `/api/documents/{id}` | Remove a document and its vectors |
| `POST` | `/api/chat` | JSON answer with citations |
| `POST` | `/api/chat/stream` | Server-sent events: `token`, `sources`, `done` |

OpenAPI: `/v3/api-docs`.

A chat body is `{ "message": "...", "history": [{ "role": "user", "content": "..." }] }`. History is optional and only used when a chat model is configured.

## Environment

See `.env.example`. The names that matter:

| Variable | Default | Role |
| --- | --- | --- |
| `DOCMIND_AI_MODE` | `fallback` | `fallback`, `ollama`, or `openai` |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/docmind` | Postgres |
| `SPRING_DATASOURCE_USERNAME` / `PASSWORD` | `docmind` | Postgres login |
| `DOCMIND_MODEL_CACHE` | `~/.docmind/models` | ONNX download cache |
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Ollama server |
| `OLLAMA_CHAT_MODEL` | `qwen2.5:0.5b` | Chat model |
| `OLLAMA_EMBED_MODEL` | `nomic-embed-text` | Embedding model |
| `OPENAI_API_KEY` | unset | Required for `openai` |
| `OPENAI_BASE_URL` | `https://api.openai.com` | Compatible server root |
| `OPENAI_CHAT_MODEL` | `gpt-4o-mini` | Chat model |
| `OPENAI_EMBED_MODEL` | `text-embedding-3-small` | Embedding model |
| `OPENAI_EMBEDDING_DIMENSIONS` | `1536` | Must match the embedding model |
| `SPRING_AI_VECTORSTORE_PGVECTOR_REMOVE_EXISTING_VECTOR_STORE_TABLE` | `false` | Drop and recreate `vector_store` on boot |

## Tests

```bash
cd backend && mvn test
cd frontend && npm test && npm run build
```

Backend tests cover chunking, citation labels, extractive sentence choice, hybrid ranking, and the hash embedding. `ChatApiTest` loads the sample library into PostgreSQL + pgvector and checks that the leave question returns “25 working days” with the HR policy citation, including the SSE stream. `PgVectorStoreContainerTest` uses Testcontainers and the `pgvector/pgvector:pg16` image. It skips when Docker is not available and runs in GitHub Actions, which also starts a pgvector service for `ChatApiTest`.

## Layout

```
backend/     Spring Boot API, chunker, retrieval, sample documents
frontend/    React + Vite + TypeScript + Tailwind chat UI
docs/        Screenshot used above
```

## Roadmap

- Hybrid search that mixes pgvector with Postgres full text, instead of ranking only the vector candidates
- A cross-encoder reranker in front of the chat model
- Authentication and a document library per user
- An evaluation set: golden questions, citation hit rate, and answer faithfulness
- Conversation memory, OCR for scanned PDFs, and incremental re-indexing

## License

MIT. See [LICENSE](LICENSE).
