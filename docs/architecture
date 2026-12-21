# Technical Architecture

## System Overview

Stickman is a locally hosted document search engine combining
full-text search, semantic vector search and Redis caching.

| Component | Responsibility |
|---|---|
| Java | Application logic and CLI |
| MongoDB | Document and embedded chunk storage |
| Ollama | Local embedding generation |
| Redis | Search caching, statistics and history |
| Docker Compose | Service configuration and orchestration |

## Architecture Diagram

```mermaid
flowchart TD
    CLI[CLI] --> Import[Import Service]
    CLI --> Search[Search Coordinator]
    Import --> Transaction[Document Chunk Transaction Service]
    Transaction --> ChunkEmbedding[Chunk Embedding Service]
    ChunkEmbedding --> Chunking[Chunk Service]
    ChunkEmbedding --> Embedding[Embedding Service]
    Embedding --> Ollama[Ollama]
    Transaction --> MongoDB[(MongoDB)]
    Search --> Redis[(Redis)]
    Search --> FullText[Full-Text Search]
    Search --> Vector[Vector Search]
    FullText --> MongoDB
    Vector --> Repository[Chunk Repository]
    Repository --> MongoDB
    Vector --> Embedding
    Vector --> Cosine[Cosine Similarity]
```

The diagram represents the intended integrated architecture.
Final import and search coordinator integration is ongoing.

## Document Import

Documents and their embedded chunks are stored in MongoDB.

The import workflow is designed to:

1. Validate the file and its content.
2. Identify new, unchanged or modified documents.
3. Split new or modified documents into chunks.
4. Generate embeddings for each chunk.
5. Store documents and chunks atomically.
6. Invalidate outdated search cache entries.

MongoDB transactions ensure consistency between documents
and their associated chunks.

## Embedding and Chunking

| Parameter | Value |
|---|---|
| Default embedding model | EmbeddingGemma |
| Embedding dimensions | 768 |
| Chunking strategy | Sliding window |
| Chunk size | 250 words |
| Overlap | 30 words (12%) |
| Step size | 220 words |

EmbeddingService communicates with Ollama through its HTTP
API using Java HttpClient and Jackson.

ChunkEmbeddingService combines text chunking and embedding
generation while preserving source metadata.

## Search

### Full-Text Search

Uses MongoDB text search to retrieve and rank documents
based on matching words and phrases.

### Vector Search

1. Validate the search query.
2. Retrieve stored chunks from MongoDB.
3. Generate a query embedding.
4. Filter invalid or incompatible chunk embeddings.
5. Calculate cosine similarity.
6. Return up to five results ranked by similarity.

The query embedding is generated once per non-empty search.

Both search strategies return the shared SearchResult record.
Full-text and vector search scores are not directly comparable.

## Data Models

### Document

| Field | Purpose |
|---|---|
| id | Unique document identifier |
| fileName | Source file name |
| filePath | Source file location |
| content | Original document content |
| hash | Change and duplicate detection |
| lastModified | File modification timestamp |

### Chunk

| Field | Purpose |
|---|---|
| documentId | Reference to the source document |
| fileName | Source file name |
| chunkIndex | Position within the document |
| text | Chunk content |
| embedding | Semantic embedding vector |
| embeddingModel | Model used to generate the embedding |

### SearchResult

| Field | Purpose |
|---|---|
| documentId | Source document identifier |
| fileName | Source file name |
| text | Matching content |
| score | Search relevance score |
| chunkIndex | Chunk position, null for full-text search |

## Caching and Statistics

Redis is responsible for:

- Search result caching with TTL.
- Search counters using INCR.
- Bounded recent search history.
- Cache invalidation following document changes.

MongoDB remains the source of truth.

## Error Handling

The application validates input and handles failures
related to database access, embedding generation and
incompatible embeddings.

Transactions protect document and chunk consistency.

Invalid mapped chunk embeddings are skipped during
vector search.

## Further Documentation

- [Architecture Decision Records](adr/)
- [Testing and Verification](testing.md)
- [Evaluation](evaluation.md)