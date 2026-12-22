# Configuration and Troubleshooting

## Service Configuration

| Service | Docker Image | Host Port | Container Port | Volume |
|---|---|---:|---:|---|
| MongoDB | `mongo:8.0` | 27017 | 27017 | mongodb-data |
| Redis | `redis:7.4` | 6380 | 6379 | redis-data |
| Ollama | `ollama/ollama:0.40.22` | 11434 | 11434 | ollama-data |

All published ports are bound to `127.0.0.1`.

MongoDB uses an automatically initialized single-node
replica set (`rs0`). Redis uses AOF persistence.

## Application Connection Settings

| Parameter | Value |
|---|---|
| MongoDB database | `nosql_project` |
| MongoDB URI | `mongodb://localhost:27017/?replicaSet=rs0&directConnection=true` |
| Redis host | `localhost` |
| Redis port | 6380 |
| Ollama host | `http://localhost:11434` |
| Embedding endpoint | `/api/embed` |

## Embedding and Search Configuration

| Parameter | Value | Configuration Location |
|---|---|---|
| Embedding model | `embeddinggemma` | `EMBEDDING_MODEL` |
| Embedding dimensions | 768 | EmbeddingService |
| Chunk size | 250 words | ChunkService |
| Chunk overlap | 30 words (12%) | ChunkService |
| Chunk step size | 220 words | ChunkService |
| Similarity metric | Cosine similarity | CosineSimilarity |
| Minimum similarity score | 0.28 | VectorSearchService |
| Maximum vector results | 5 | VectorSearchService |

Chunking and search parameters are defined in the Java
implementation.

Changing chunking parameters requires regenerating
existing chunks and embeddings.

## Redis Configuration

| Parameter | Value |
|---|---|
| Cache TTL | 300 seconds |
| Cache key format | `cache:<searchType>:<query>` |
| Search history key | `history:searches` |
| Maximum history entries | 20 |

The TTL is defined in `CacheService` and the history
limit in `SearchHistoryService`.

Cache invalidation removes keys matching `cache:*`
without affecting statistics or history.

## Service Verification

```bash
docker compose ps -a
```

### MongoDB

```bash
docker compose exec mongodb mongosh --quiet --eval "rs.status().members[0].stateStr"
```

Expected response: `PRIMARY`.

### Redis

```bash
docker compose exec redis redis-cli ping
```

Expected response: `PONG`.

### Ollama

```bash
docker compose logs ollama-init
docker compose exec ollama ollama list
```

Expected default model: `embeddinggemma:latest`.

The `ollama-init` service should exit with code 0.

## Changing the Embedding Model

The default model is `embeddinggemma`.

Select an alternative model using PowerShell:

```powershell
$env:EMBEDDING_MODEL = "bge-m3"
docker compose up -d
```

Restore the default:

```powershell
Remove-Item Env:EMBEDDING_MODEL
docker compose up -d
```

Docker Compose and the Java application must use
the same model configuration.

When using IntelliJ IDEA, update or remove
`EMBEDDING_MODEL` in the Run/Debug Configurations.

Changing models requires:

- Regenerating existing document embeddings.
- Invalidating outdated cached search results.
- Re-evaluating retrieval quality and similarity thresholds.

Model changes do not automatically regenerate embeddings.
Reimporting unchanged files may be skipped by duplicate detection.

A fresh document collection is recommended when
experimenting with alternative models.

Back up important data before rebuilding collections.

## Persistent Storage

Stop services while preserving persistent data:

```bash
docker compose down
```

Remove services and associated volumes:

```bash
docker compose down -v
```

**Warning:** Removing volumes deletes stored documents,
chunks, Redis data and downloaded models.

## Troubleshooting

| Issue | Recommended Action |
|---|---|
| MongoDB connection timeout | Verify container health and replica set status. |
| MongoDB transaction failure | Verify that MongoDB reports PRIMARY. |
| Redis connection refused | Verify Redis availability and host port 6380. |
| Embedding model unavailable | Check initialization logs and installed models. |
| Embedding request timeout | Verify Ollama availability and model loading. |
| Port already occupied | Check for conflicting containers or processes. |
| Incompatible embeddings | Verify model configuration and regenerate embeddings. |
| No vector search results | Verify stored chunks, model compatibility and similarity threshold. |
| Unexpected cached results | Check TTL and invalidation. Restart the application to retry startup invalidation. |
| Compilation failure | Verify JDK 27 and Maven configuration. |
| Integration tests fail | Verify that required Docker Compose services are running and healthy. |

### Outdated MongoDB Container

Recreate MongoDB without removing its persistent volume:

```bash
docker compose up -d --force-recreate mongodb
```

Wait until MongoDB is healthy and reports `PRIMARY`.

## Diagnostic Commands

### Stored Documents and Chunks

```bash
docker compose exec mongodb mongosh --quiet --eval "db.getSiblingDB('nosql_project').documents.countDocuments({})"
```

```bash
docker compose exec mongodb mongosh --quiet --eval "db.getSiblingDB('nosql_project').chunks.countDocuments({})"
```

### Search Cache

List cache keys:

```bash
docker compose exec redis redis-cli --scan --pattern "cache:*"
```

Inspect the remaining TTL of a cache entry:

```bash
docker compose exec redis redis-cli TTL "cache:fulltext:Saturn"
```

TTL responses:

- Positive value: remaining lifetime in seconds.
- `-2`: key does not exist.
- `-1`: key has no expiration.

### Search History

```bash
docker compose exec redis redis-cli LRANGE history:searches 0 -1
```

All diagnostic commands above are read-only.

## Further Documentation

- [Technical Architecture](architecture.md)
- [Architecture Decision Records](adr/)
- [Testing and Verification](testing.md)
- [Evaluation](evaluation.md)