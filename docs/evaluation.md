# Evaluation

## Embedding Model Evaluation

EmbeddingGemma was evaluated before integration to verify
local execution, embedding generation and multilingual
semantic similarity.

### Semantic Similarity

| Comparison | Cosine Similarity |
|---|---:|
| Identical sentences | 1.0000 |
| Related Swedish sentences | 0.8252 |
| Related Swedish and English sentences | 0.8146 |
| Related English sentences | 0.7868 |
| Unrelated Swedish sentences | 0.3420 |
| Unrelated Swedish and English sentences | 0.2713 |
| Unrelated English sentences | 0.2542 |

Related texts consistently received higher similarity scores
than unrelated texts, including across language boundaries.

These preliminary results support the selection of
EmbeddingGemma for Swedish and English semantic search.

See [ADR 0002](adr/0002-select-embeddinggemma.md).

## Chunking Evaluation

A 650-word document was processed using the selected
sliding-window chunking strategy.

| Chunk | Word Count | Embedding Dimensions |
|---|---:|---:|
| 0 | 250 | 768 |
| 1 | 250 | 768 |
| 2 | 210 | 768 |

The results verified chunk boundaries, overlapping content
and consistent embedding dimensions.

### Alternative Strategy

Recursive chunking was evaluated as an alternative to
sliding-window chunking.

| Test Category | Result |
|---|---|
| Unit tests | 18/18 passed |
| Integration tests | 6/7 passed |

One cross-language retrieval test ranked an unexpected
chunk first.

The experiment did not demonstrate sufficient improvements
to justify the additional implementation complexity.

Sliding-window chunking was therefore retained.

See [ADR 0004](adr/0004-evaluate-recursive-chunking.md).

## Semantic Search Evaluation

A standalone vector search demo was evaluated using six
embedded documents covering different subject areas.

| Search Query | Top Result | Similarity |
|---|---|---:|
| Breaking out of jail | prison.txt | 0.6222 |
| A delicious dessert | cooking.txt | 0.4236 |
| Vilken planet har ringar? | space.txt | 0.5131 |
| How to repair a broken bicycle | prison.txt | 0.3017 |

All three queries with relevant documents retrieved the
expected document in first place.

The results demonstrate synonym recognition, conceptual
similarity and cross-language retrieval within the test dataset.

The unrelated bicycle query received a lower similarity score.
No minimum similarity threshold is currently applied.

## Performance Observations

Preliminary execution times were measured using six
embedded chunks stored in memory.

| Scenario | Execution Time |
|---|---:|
| Breaking out of jail | 40.17 ms |
| A delicious dessert | 24.12 ms |
| Vilken planet har ringar? | 23.53 ms |
| How to repair a broken bicycle | 31.42 ms |
| Average search time | 29.81 ms |
| Repeated search | 17.45 ms |
| First search after restarting Ollama | 4642.15 ms |

The increased execution time following an Ollama restart
is likely associated with model loading and initialization.

These observations illustrate the potential benefit of
caching repeated search queries.

MongoDB retrieval and Redis caching were not included
in these measurements.

## Fault Simulation

| Scenario | Observed Behaviour |
|---|---|
| Blank query | Validation message displayed |
| Incompatible embedding dimensions | Invalid chunk skipped |
| Corrupted embedding present | Valid rankings remained unchanged |
| Ollama unavailable | Communication failure detected |
| Failed search | Error handled without terminating the demo |
| Ollama restarted | Search functionality recovered |

## Limitations

- Evaluation was conducted using a limited dataset.
- Performance measurements are hardware-dependent.
- Exhaustive vector search may become inefficient with
  larger document collections.
- No minimum similarity threshold has been established.

The results are preliminary observations rather than
a controlled scalability benchmark.

## MongoDB Full-Text Search Verification

Full-text search was verified locally using MongoDB integration tests.

| Verification | Result |
|---|---|
| Single-term search | Passed |
| No matching documents | Passed |
| Multiple matches and relevance ordering | Passed |
| Invalid query handling | Passed |
| Swedish character matching | Passed |
| Short text excerpts | Passed |
| Multi-word query excerpts | Passed |

All seven integration tests passed.

The tests confirm functional correctness for the evaluated scenarios. They do not establish search latency, throughput or retrieval quality on larger datasets.

Current limitations:

- MongoDB text relevance scores differ from vector similarity scores.
- Swedish stemming has not been evaluated.
- Excerpts use basic string matching rather than MongoDB-generated highlighting.
- Performance under larger document collections has not been measured.

## Demo Dataset Evaluation

The demo dataset was evaluated using the actual chunking,
embedding, MongoDB persistence and vector search components.

| Metric | Result |
|---|---:|
| Documents processed | 9 |
| Expected chunks | 37 |
| Generated chunks | 37 |
| Persisted chunks | 37 |
| Total indexing time | 7.05 s |
| Correct top-ranked document | 7/7 |
| Successful cross-language queries | 4/4 |
| Average search time | 34.62 ms |
| Search time range | 26.78–44.36 ms |

All seven relevant queries returned the expected document
as the highest-ranked result. Relevant queries achieved
similarity scores between 0.3468 and 0.5567, while the
unrelated query achieved a maximum score of 0.1453.

### Transactional Import Integration

The demo dataset was evaluated using the actual FileImportService,
DocumentChunkTransactionService, MongoDB repositories and
VectorSearchService in an isolated test database.

| Verification | Result |
|---|---|
| Initial import | 9 documents, 37 chunks |
| Initial import time | 13.39 s |
| Duplicate import | 9 skipped, 0 new chunks |
| Semantic and multilingual search | 7/7 correct top-ranked documents |
| Document update | 3 old chunks replaced by 1 new chunk |
| Document ID preservation | Passed |
| Edge-case directory | 1 imported, 1 skipped, 2 failed as expected |
| Invalid path handling | Passed |

All assertions passed. Similarity scores matched the previous
demo dataset evaluation to the reported precision.

The test database and temporary document copies were removed
after execution.

This evaluation excludes CLI integration, full-text search,
Redis caching, transaction failure simulation and automatic
recovery of missing chunks.

### Chunk Boundary Verification

| Words | Expected chunks | Actual chunk sizes | Result |
|---:|---:|---|---|
| 250 | 1 | 250 | Pass |
| 251 | 2 | 250, 31 | Pass |
| 470 | 2 | 250, 250 | Pass |
| 471 | 3 | 250, 250, 31 | Pass |

All boundary cases passed, including verification of the
30-word overlap and maximum chunk size.

### Limitations

- Evaluation was performed locally using a small dataset.
- Search timings include MongoDB retrieval, query embedding
  and cosine similarity ranking, but exclude Redis caching.
- No minimum similarity threshold is applied.
- Full CLI and import integration testing remains separate.

See [demo queries](../demo-data/demo-queries.md) for
the dataset and suggested verification scenarios.

## Redis Cache Performance

Three vector search queries were executed twice through
the integrated CLI after warming up the embedding model.

| Query | Cache Miss | Cache Hit |
|---|---:|---:|
| A former jail located on an island | 126.20 ms | 17.96 ms |
| Vilken planet har stora ringar? | 88.25 ms | 10.13 ms |
| Insects that produce honey | 121.50 ms | 12.73 ms |
| **Average** | **111.98 ms** | **13.61 ms** |

Redis caching reduced the average search time by 87.85%,
corresponding to a speedup of approximately 8.23 times.

Measurements include search coordination, Redis operations
and retrieval, but exclude CLI result rendering.

These results represent preliminary local measurements
rather than a controlled performance benchmark.