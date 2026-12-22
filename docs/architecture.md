# Technical Architecture

## System Overview

Stickman combines full-text search, semantic vector search
and Redis caching in a locally hosted Java application.

| Component | Responsibility |
|---|---|
| Java | Application logic and CLI |
| MongoDB | Document and chunk storage |
| Ollama | Local embedding generation |
| Redis | Caching, statistics and history |
| Docker Compose | Service orchestration |

## Architecture Diagram

```mermaid
flowchart TD
    CLI[CLI Menu] --> ImportCoordinator[Import Coordinator]
    CLI --> Search[Search Coordinator]
    CLI --> Statistics[Statistics Service]
    CLI --> History[Search History Service]

    ImportCoordinator --> Import[File Import Service]
    ImportCoordinator --> Cache[Cache Service]

    Import --> DocumentRepository[Document Repository]
    Import --> ChunkRepository[Chunk Repository]
    Import --> Transaction[Document Chunk Transaction Service]

    Transaction --> DocumentRepository
    Transaction --> ChunkRepository
    Transaction --> ChunkEmbedding[Chunk Embedding Service]

    ChunkEmbedding --> Chunking[Chunk Service]
    ChunkEmbedding --> Embedding[Embedding Service]
    Embedding --> Ollama[Ollama]

    DocumentRepository --> MongoDB[(MongoDB)]
    ChunkRepository --> MongoDB

    Search --> Cache
    Search --> Statistics
    Search --> History

    Cache --> Redis[(Redis)]
    Statistics --> Redis
    History --> Redis

    Search --> FullText[Full-Text Search Service]
    Search --> Vector[Vector Search Service]

    FullText --> MongoDB
    Vector --> ChunkRepository
    Vector --> Embedding
    Vector --> Cosine[Cosine Similarity]
```

`Main` initializes connections, repositories, services
and coordinators before starting the CLI.

Constructor-based dependency injection allows components
to be tested independently.

## Document Import

1. Validate the file path, type and content.
2. Identify the document using its normalized file path.
3. Detect content changes using a content hash.
4. Generate chunks and embeddings when required.
5. Store documents and chunks atomically.
6. Invalidate outdated search cache entries.

Unchanged documents with valid stored chunks are skipped.
Modified documents or documents with missing or outdated
chunks are processed again.

Embeddings are generated and validated before transactions begin.
MongoDB transactions ensure atomic document and chunk writes.
Failed embedding generation or transaction rollback preserves
existing document and chunk data.

Directory imports process files individually and return
a summary of successful, skipped and failed imports.

## Embedding and Chunking

`ChunkService` uses sliding-window chunking with overlapping
chunks to preserve context across chunk boundaries.

`EmbeddingService` communicates with Ollama through its
HTTP API using Java HttpClient and Jackson.

`ChunkEmbeddingService` combines chunking and embedding
generation while preserving source metadata.

Embeddings use primitive `float[]` arrays in Java to reduce
boxing and memory overhead. Cosine similarity calculations
use double-precision arithmetic.

Embeddings are converted to BSON doubles at the MongoDB
persistence boundary, preserving the existing storage format.

See [Configuration](configuration.md) for model and
chunking parameters.

## Search

### Full-Text Search

`FullTextSearchService` performs document-level searches
using MongoDB's `$text` operator and a text index on
the document content field.

Matching documents are ranked using MongoDB's `textScore`
and mapped to `SearchResult` records with `chunkIndex = null`.

Results include text excerpts of approximately 200 characters.
Excerpt generation attempts to locate the complete search
phrase or an individual matching term.

### Vector Search

`VectorSearchService` performs exhaustive vector search
within the Java application.

1. Validate the query.
2. Retrieve stored chunks from MongoDB.
3. Return an empty list if no chunks exist.
4. Generate the query embedding once.
5. Skip invalid or incompatible chunk embeddings.
6. Calculate cosine similarity.
7. Exclude results below the similarity threshold.
8. Return up to five chunks ranked by descending similarity.

Both search strategies return the shared `SearchResult`
record. Their relevance scores are not directly comparable.

See [Evaluation](evaluation.md) for retrieval results
and similarity threshold selection.

## Data Models

### Document

| Field | Purpose |
|---|---|
| id | Unique document identifier |
| fileName | Source filename |
| filePath | Normalized source file location |
| content | Original document content |
| hash | SHA-256 hash for change and duplicate detection |
| lastModified | File modification timestamp |
| chunksContentHash | Content hash associated with stored chunks, used to detect outdated chunks |

### Chunk

| Field | Purpose |
|---|---|
| documentId | Source document identifier |
| fileName | Source filename |
| chunkIndex | Position within the document |
| text | Chunk content |
| embedding | Semantic embedding vector |
| embeddingModel | Model used to generate the embedding |

### SearchResult

| Field | Purpose |
|---|---|
| documentId | Source document identifier |
| fileName | Source filename |
| text | Matching content |
| score | Search relevance score |
| chunkIndex | Chunk position, null for full-text search |

### Workflow Results

| Record | Purpose |
|---|---|
| SearchResponse | Search results and cache hit status |
| ImportResult | Import counts, created chunks and errors |

## Caching, Statistics and Search History

`SearchCoordinator` manages cache lookups, search execution,
statistics and history.

- Cache hits bypass the underlying search service.
- Successful searches, including empty results, can be cached.
- Failed searches are not cached.
- Statistics use Redis counters.
- History uses a bounded Redis list.

`ImportCoordinator` invalidates cached results when document
content may have changed. Skipped unchanged documents preserve
the existing cache.

Failed or uncertain import outcomes trigger conservative
invalidation. Incomplete invalidation is retried before
subsequent cache operations.

Startup invalidation protects against stale results
following previous interruptions.

MongoDB remains the source of truth. Search execution
can continue without Redis when cache operations fail.

## Error Handling

- Input validation rejects invalid paths and queries.
- Embedding validation rejects malformed or incompatible vectors.
- Transactions protect document and chunk consistency.
- Handled import and search failures return users to the CLI.
- Redis failures are handled separately from document storage.

## Architectural Limitations

- Exhaustive vector search scales with the number of stored
  chunks and embedding dimensions.
- Primitive arrays reduce application memory overhead but
  do not reduce BSON storage size.
- A fixed similarity threshold cannot guarantee relevance.
- Multiple chunks from the same document may appear in results.

## Further Documentation

- [Architecture Decision Records](adr/)
- [Configuration and Troubleshooting](configuration.md)
- [Testing and Verification](testing.md)
- [Evaluation](evaluation.md)