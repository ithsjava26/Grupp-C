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

Run the complete Maven test suite:

```bash
mvn clean verify
```

Alternatively, use the Maven lifecycle in IntelliJ IDEA.

Maven Surefire executes classes ending in `Test`.
Maven Failsafe executes classes ending in `IT`.

Redis integration tests currently run through Surefire
because their class names end in `Test`.

## Automated Test Summary

### Embedding and Vector Search

| Component | Unit Tests | Integration Tests | Status |
|---|---:|---:|---|
| EmbeddingService | 17 | 5 | Passed |
| ChunkService | 12 | 0 | Passed |
| ChunkEmbeddingService | 16 | 3 | Passed |
| CosineSimilarity | 19 | 5 | Passed |
| VectorSearchService | 34 | 8 | Passed |
| **Total** | **98** | **21** | **119 passed** |

Test coverage includes input validation, error handling,
chunk boundaries, embedding compatibility, mathematical
correctness, similarity filtering, semantic retrieval
and cross-language search.

### MongoDB and Document Import

| Component | Unit Tests | Integration Tests | Status |
|---|---:|---:|---|
| ChunkRepository | 0 | 22 | Passed |
| MongoConnection | 0 | 8 | Passed |
| MongoTransaction | 0 | 2 | Passed |
| DocumentChunkTransactionService | 0 | 10 | Passed |
| DocumentRepository | 0 | 16 | Passed |
| FileImportService | 8 | 13 | Passed |
| HashUtil | 3 | 0 | Passed |
| FullTextSearchService | 0 | 7 | Passed |
| **Total** | **11** | **78** | **89 passed** |

Test coverage includes:

- MongoDB connectivity and document persistence.
- Repository operations and chunk replacement.
- Transaction commits and rollback.
- Duplicate detection and document updates.
- Invalid and unsupported files.
- Embedding storage and compatibility.
- Full-text search and relevance ranking.

MongoDB integration tests use isolated databases with
automatic test data cleanup.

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
- Handling of uncertain and partially successful imports.
- Preservation of cached results when unchanged files are skipped.

Run tests against a development environment, as cache
invalidation tests remove existing cached search results.

### Final Automated Test Results

| Maven Test Suite | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| Surefire | 154 | 0 | 0 | 0 |
| Failsafe | 99 | 0 | 0 | 0 |
| **Total** | **253** | **0** | **0** | **0** |

The complete Maven verification finished successfully
in 45.138 seconds on 2026-12-22.

## End-to-End Testing

Manual end-to-end testing was performed through the
integrated CLI using real MongoDB, Redis and Ollama services.

### Test Environment

| Component | Configuration |
|---|---|
| Test date | 2026-12-22 |
| Operating system | Windows 11 |
| Java | OpenJDK 27 |
| Execution environment | IntelliJ IDEA |
| MongoDB | 8.0, single-node replica set |
| Redis | 7.4 |
| Ollama | 0.40.22 |
| Embedding model | EmbeddingGemma |
| Tested commit | `cdcf26e` |

All required Docker services were verified before testing.
Temporary test documents were created outside the repository.

Subsequent changes to testing infrastructure and documentation
did not modify production source code.

### Tested Scenarios

#### Import and Storage

| Scenario | Expected Behaviour | Actual Behaviour | Status |
|---|---|---|---|
| Single file import | Store document and chunks | One document and one chunk created | PASS |
| Directory import | Import supported files | TXT and Markdown files imported | PASS |
| Duplicate detection | Skip unchanged documents | Two unchanged documents skipped | PASS |
| Document updates and chunk replacement | Preserve document ID and replace old chunks | Verified directly in MongoDB | PASS |
| Invalid, empty and unsupported files | Handle invalid input without terminating | Invalid files rejected and partial directory import completed | PASS |

#### Search

| Scenario | Expected Behaviour | Actual Behaviour | Status |
|---|---|---|---|
| Full-text keyword search | Return matching documents | Expected document returned | PASS |
| Full-text phrase search | Match exact phrases | Correct phrase matched; reversed phrase returned no results | PASS |
| Semantic search | Retrieve semantically relevant content | Relevant documents returned | PASS |
| Swedish and cross-language search | Retrieve relevant content across languages | Verified after correcting input encoding | PASS |
| Similarity ranking and filtering | Return up to five ranked results above or equal to the threshold | Ranking and threshold of 0.28 verified | PASS |

#### Redis

| Scenario | Expected Behaviour | Actual Behaviour | Status |
|---|---|---|---|
| Cache miss | Execute search and cache results | Uncached search completed | PASS |
| Cache hit | Return previously cached results | Repeated searches returned cache hits | PASS |
| Cache invalidation after import | Remove outdated cached results | Newly imported document became searchable | PASS |
| Cache preservation after skipped import | Retain valid cached results | Cache hit preserved | PASS |
| TTL expiration | Automatically remove expired cache entries | TTL reached -2 and subsequent search missed the cache | PASS |
| Search statistics | Correctly track searches and cache outcomes | Counters increased by expected values | PASS |
| Search history | Retain the latest 20 searches and support replay | Verified after correcting input encoding | PASS |
| Cache recovery | Recover from malformed cached data | Invalid JSON replaced by valid search results | PASS |

#### Reliability

| Scenario | Expected Behaviour | Actual Behaviour | Status |
|---|---|---|---|
| Persistence after restart | Preserve documents, chunks, history and statistics | Data remained available after Docker service restart | PASS |
| Controlled service failure | Handle unavailable services without terminating the CLI | Redis, MongoDB and Ollama failures handled | PASS |
| Recovery after restart | Resume operations when services become available | All three services recovered without restarting the CLI during outage tests | PASS |

### Observed Cache Behaviour

- Cached search results expire after 300 seconds.
- Empty search results are cached.
- Successful document imports invalidate outdated search results.
- Skipped imports preserve cache entries.
- Corrupted cache entries are replaced by newly retrieved results.
- Search execution remains available during Redis outages.
- Cache entries are invalidated during application startup.

During the cache statistics verification, four searches
produced exactly two cache hits and two cache misses.

### Discovered Issues and Resolutions

#### Swedish Input Encoding

Swedish characters were incorrectly decoded during CLI input
when running the application through IntelliJ IDEA on Windows.

The issue was resolved by adding the following JVM option
to the application run configuration:

```text
-Dstdin.encoding=UTF-8
```

Swedish search queries and search history were successfully
verified after applying this configuration.

No production source code changes were required.
Previously stored malformed history entries are not
automatically corrected.

### Known Limitations

- Redis statistics and history are unavailable during Redis outages.
- MongoDB and Ollama failures may involve connection timeouts.
- Semantic similarity filtering cannot guarantee perfect relevance.
- Manual service outage testing was performed against a running
  application, not during application startup.
- Transaction rollback is covered by automated integration tests
  and was not separately induced through the CLI.

### Final End-to-End Summary

| Category | Passed | Failed |
|---|---:|---:|
| Import and storage | 5 | 0 |
| Search | 5 | 0 |
| Redis | 8 | 0 |
| Reliability | 3 | 0 |
| **Total** | **21** | **0** |

All defined end-to-end scenarios passed after resolving
the input encoding issue.

## Further Documentation

Experimental results, semantic similarity measurements
and performance observations are available in
[Evaluation](evaluation.md).