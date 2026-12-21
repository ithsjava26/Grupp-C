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

### Redis

| Component | Integration Tests | Status |
|---|---:|---|
| RedisConnection | 3 | Passed |
| CacheService | 6 | Passed |
| StatisticsService | 6 | Passed |
| SearchHistoryService | 5 | Passed |
| SearchCoordinator | 15 | Passed |
| **Total** | **35** | **35 passed** |

Test coverage includes:

- Redis connectivity, data storage and TTL expiration.
- Cache hits, misses, invalidation and serialization.
- Separate cache entries for different search types.
- Search counters and cache hit rate calculation.
- Search history ordering and retention limits.
- Invalid search input and empty search results.
- Recovery from corrupted cached data.
- Continued search execution during Redis failures.

These tests use a local Redis instance and simulated
search services where applicable.

Run tests against a development environment, as cache
invalidation tests remove existing cached search results.

## End-to-End Verification

The following checklist covers the main assignment requirements.

### Document Import

- [ ] Import TXT and Markdown files.
- [ ] Import directories containing multiple documents.
- [ ] Handle invalid paths, empty and unsupported files.
- [ ] Skip unchanged documents and update modified documents.
- [ ] Verify document and chunk persistence.

### Search

- [ ] Full-text search using words and phrases.
- [ ] Semantic vector search.
- [ ] English, Swedish and cross-language retrieval.
- [ ] Correct ranking, scores and source metadata.

### Redis

- [ ] Cache hits, misses and TTL expiration.
- [ ] Cache invalidation after document changes.
- [ ] Search statistics and counters.
- [ ] Bounded recent search history.

### Reliability

- [ ] Controlled handling of invalid input.
- [ ] Controlled handling of unavailable services.
- [ ] Transaction rollback on failure.
- [ ] Recovery after service restart.

## Further Documentation

Experimental results, semantic similarity measurements
and performance observations are available in
[Evaluation](evaluation.md).