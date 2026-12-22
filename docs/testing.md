# Testing and Verification

## Testing Strategy

The application uses JUnit 5 and Maven for automated testing,
combined with manual end-to-end verification.

Unit tests verify isolated application logic, while integration
tests verify communication with MongoDB, Ollama and Redis.

## Running Tests

Start the required external services:

```bash
docker compose up -d
```

Ensure that all required services are available and that
EmbeddingGemma has been initialized.

Run the standard Maven test suite:

```bash
mvn clean test
```

Alternatively, use the Maven lifecycle in IntelliJ IDEA.

Test classes ending in IT are excluded from the default
Maven Surefire execution and can be run manually through
IntelliJ IDEA.

## Automated Test Summary

### Embedding and Vector Search

| Component | Unit Tests | Integration Tests | Status |
|---|---:|---:|---|
| EmbeddingService | 16 | 5 | Passed |
| ChunkService | 12 | 0 | Passed |
| ChunkEmbeddingService | 16 | 3 | Passed |
| CosineSimilarity | 18 | 5 | Passed |
| VectorSearchService | 31 | 7 | Passed |
| **Total** | **93** | **20** | **113 passed** |

Test coverage includes input validation, error handling,
chunk boundaries, embedding compatibility, mathematical
correctness, semantic retrieval and cross-language search.

### MongoDB

MongoTransactionTest verifies:

- Successful transaction commits.
- Transaction rollback.
- Operations across multiple collections.

Integration tests use isolated databases with automatic
test data cleanup.

### Redis and Import Coordination

| Component | Unit Tests | Integration Tests | Status |
|---|---:|---:|---|
| RedisConnection | 0 | 3 | Passed |
| CacheService | 0 | 8 | Passed |
| StatisticsService | 0 | 6 | Passed |
| SearchHistoryService | 0 | 5 | Passed |
| SearchCoordinator | 0 | 15 | Passed |
| ImportCoordinator | 8 | 0 | Passed |
| **Total** | **8** | **37** | **45 passed** |

Test coverage includes:

- Redis connectivity, data storage and TTL expiration.
- Cache hits, misses, invalidation and serialization.
- Separate cache entries for different search types.
- Search counters and cache hit rate calculation.
- Search history ordering and retention limits.
- Invalid search input and empty search results.
- Recovery from corrupted cached data.
- Continued search execution during Redis failures.
- Recovery from incomplete cache invalidation.
- Cache invalidation after document imports and updates.
- Handling of uncertain import outcomes.
- Preservation of cached results when unchanged files are skipped.

These tests use a local Redis instance and simulated
search or import services where applicable.

Run tests against a development environment, as cache
invalidation tests remove existing cached search results.

## End-to-End Verification

The following checklist covers the main assignment requirements.

### Document Import

- [x] Import TXT and Markdown files.
- [x] Import directories containing multiple documents.
- [x] Handle invalid paths, empty and unsupported files.
- [x] Skip unchanged documents and update modified documents.
- [x] Verify document and chunk persistence.

### Search

- [ ] Full-text search using words and phrases.
- [x] Semantic vector search.
- [x] English, Swedish and cross-language retrieval.
- [x] Correct ranking, scores and source metadata.

### Redis

- [x] Cache hits and misses.
- [ ] Manual verification of TTL expiration.
- [x] Cache invalidation after document changes.
- [x] Search statistics and counters.
- [x] Bounded recent search history.

TTL expiration is also covered by automated Redis tests.

### Reliability

- [x] Controlled handling of invalid input.
- [x] Controlled handling of Redis failures.
- [x] Recovery after Redis restart.
- [x] Cache invalidation after application restart.
- [x] Manual verification of TTL expiration.
- [ ] Manual verification of unavailable MongoDB and Ollama services.
- [ ] End-to-end transaction rollback verification.

Transaction rollback is covered by automated MongoDB tests.

## Further Documentation

Experimental results, semantic similarity measurements
and performance observations are available in
[Evaluation](evaluation.md).