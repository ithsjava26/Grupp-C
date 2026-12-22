# Evaluation

## Embedding Model Evaluation

EmbeddingGemma was evaluated for local execution and
multilingual semantic similarity.

| Comparison | Cosine Similarity |
|---|---:|
| Identical sentences | 1.0000 |
| Related Swedish sentences | 0.8252 |
| Related Swedish and English sentences | 0.8146 |
| Related English sentences | 0.7868 |
| Unrelated Swedish sentences | 0.3420 |
| Unrelated Swedish and English sentences | 0.2713 |
| Unrelated English sentences | 0.2542 |

Results supported the selection of EmbeddingGemma for
Swedish and English semantic search.

See [ADR 0002](adr/0002-select-embeddinggemma.md).

## Chunking Evaluation

A 650-word document generated three chunks of 250, 250
and 210 words, each with 768 embedding dimensions.

### Boundary Verification

| Words | Expected Chunks | Actual Chunk Sizes | Result |
|---:|---:|---|---|
| 250 | 1 | 250 | Pass |
| 251 | 2 | 250, 31 | Pass |
| 470 | 2 | 250, 250 | Pass |
| 471 | 3 | 250, 250, 31 | Pass |

All cases satisfied the maximum chunk size and 30-word overlap.

### Alternative Strategy

Recursive chunking was evaluated as an alternative.

| Test Category | Result |
|---|---|
| Unit tests | 18/18 passed |
| Integration tests | 6/7 passed |

One cross-language test ranked an unexpected chunk first.
The results did not justify the additional complexity,
so sliding-window chunking was retained.

See [ADR 0004](adr/0004-evaluate-recursive-chunking.md).

## Preliminary Vector Search Evaluation

Six embedded chunks were evaluated in memory before
MongoDB integration and threshold filtering.

| Query | Top Result | Similarity | Time |
|---|---|---:|---:|
| Breaking out of jail | prison.txt | 0.6222 | 40.17 ms |
| A delicious dessert | cooking.txt | 0.4236 | 24.12 ms |
| Vilken planet har ringar? | space.txt | 0.5131 | 23.53 ms |
| How to repair a broken bicycle | prison.txt | 0.3017 | 31.42 ms |

| Performance Metric | Result |
|---|---:|
| Average search time | 29.81 ms |
| Repeated search | 17.45 ms |
| First search after restarting Ollama | 4642.15 ms |

All three relevant queries ranked the expected document first.
The unrelated query still returned results. The slower first
search after restarting Ollama was likely due to model loading.

Measurements exclude MongoDB retrieval and Redis caching.

## Fault Simulation

| Scenario | Observed Behaviour |
|---|---|
| Blank query | Validation message displayed |
| Incompatible embedding dimensions | Invalid chunk skipped |
| Corrupted embedding present | Valid rankings remained unchanged |
| Ollama unavailable | Communication failure detected |
| Failed search | Demo continued without termination |
| Ollama restarted | Search functionality recovered |

## MongoDB Full-Text Search Verification

| Integration Test Scenario | Result |
|---|---|
| Single-term search | Pass |
| No matching documents | Pass |
| Multiple matches and relevance ordering | Pass |
| Invalid query handling | Pass |
| Swedish character matching | Pass |
| Short text excerpts | Pass |
| Multi-word query excerpts | Pass |

All seven integration tests passed.

Swedish stemming was not evaluated. Excerpts use basic
string matching rather than MongoDB-generated highlighting.
Tests verify functionality, not retrieval quality or performance
at scale.

## Demo Dataset Evaluation

The actual chunking, embedding, MongoDB persistence and
vector search components were evaluated before primitive
array refactoring and threshold filtering.

| Metric | Result |
|---|---:|
| Documents processed | 9 |
| Expected/generated/persisted chunks | 37/37/37 |
| Total indexing time | 7.05 s |
| Correct top-ranked document | 7/7 |
| Successful cross-language queries | 4/4 |
| Average search time | 34.62 ms |
| Search time range | 26.78–44.36 ms |
| Relevant top similarity scores | 0.3468–0.5567 |
| Unrelated top similarity score | 0.1453 |

Search timings include MongoDB retrieval, query embedding
and ranking, but exclude Redis caching.

### Transactional Import Integration

Actual import and search components were evaluated using
an isolated MongoDB database.

| Verification | Result |
|---|---|
| Initial import | 9 documents, 37 chunks |
| Initial import time | 13.39 s |
| Duplicate import | 9 skipped, 0 new chunks |
| Semantic and multilingual search | 7/7 correct top-ranked documents |
| Document update | 3 old chunks replaced by 1 new chunk |
| Document ID preservation | Pass |
| Edge-case directory | 1 imported, 1 skipped, 2 failed as expected |
| Invalid path handling | Pass |

All assertions passed. Similarity scores matched the previous
evaluation to the reported precision. Temporary data was removed.

This evaluation excludes CLI, full-text search, Redis,
transaction failure simulation and missing-chunk recovery.

See [Demo Queries](../demo-data/demo-queries.md).

## Primitive Array Refactoring

The transition from `List<Double>` to `float[]` was verified
through regression tests covering embedding validation,
cosine similarity, BSON compatibility, search ranking and
storage consistency.

Subsequent retrieval evaluation verified semantic and
multilingual search using the refactored implementation.
Memory and garbage collection improvements were not benchmarked.

See [ADR 0009](adr/0009-use-primitive-float-arrays.md).

## Similarity Threshold Evaluation

EmbeddingGemma was evaluated using 9 documents, 37 chunks
and 19 queries: 12 relevant, 5 unrelated and 2 broad or ambiguous.

The unfiltered top-five results were compared across 14
threshold configurations using filename-based relevance labels.
Broad and ambiguous queries were excluded from aggregate counts.

### Threshold Comparison

| Threshold | Relevant Queries Successful | Unrelated Queries Rejected | Expected Chunks | Other Chunks |
|---|---:|---:|---:|---:|
| Disabled | 12/12 | 0/5 | 39 | 46 |
| 0.00 | 12/12 | 0/5 | 39 | 46 |
| 0.20 | 12/12 | 3/5 | 39 | 16 |
| 0.25 | 12/12 | 4/5 | 38 | 8 |
| 0.26 | 12/12 | 4/5 | 38 | 6 |
| 0.27 | 12/12 | 4/5 | 38 | 4 |
| **0.28** | **12/12** | **4/5** | **38** | **3** |
| 0.29 | 12/12 | 4/5 | 36 | 2 |
| 0.30 | 12/12 | 4/5 | 33 | 2 |
| 0.31 | 12/12 | 4/5 | 33 | 2 |
| 0.32 | 12/12 | 4/5 | 29 | 2 |
| 0.33 | 12/12 | 4/5 | 29 | 2 |
| 0.34 | 12/12 | 4/5 | 27 | 2 |
| 0.35 | 11/12 | 5/5 | 23 | 1 |

Success means retrieving at least one expected document.
Rejection means returning no results for an unrelated query.

### Decision and Production Verification

A threshold of **0.28** was selected. Increasing it to 0.29
removed one additional unexpected chunk but two expected
chunks. At 0.35, one relevant query failed entirely.

All 19 queries were repeated using the production implementation.

| Metric | Result |
|---|---:|
| Successful relevant queries | 12/12 |
| Correct top-ranked documents | 12/12 |
| Successful cross-language queries | 4/4 |
| Unrelated queries rejected | 4/5 |
| Expected chunks retained | 38/39 (97.4%) |
| Other chunks removed | 43/46 (93.5%) |

Production results matched the evaluation, respected the
threshold and retained descending similarity ordering.

### Observed Limitations

| Query | Observation |
|---|---|
| Hur stickar man en halsduk? | Two unrelated honeybee chunks remained (0.3460 and 0.2815). |
| Vilken planet har stora ringar? | A Mars chunk remained among Saturn results. |
| Space exploration | Black hole chunks remained; expected Mars and Saturn results were excluded. |
| Intelligence | Only one AI chunk remained. |

A separate integration dataset returned an unrelated prison
chunk for a dishwasher query (0.2972), demonstrating that
threshold effectiveness depends on the document collection.

See [ADR 0010](adr/0010-introduce-similarity-threshold.md).

## Redis Cache Performance

Three vector queries were executed twice through the
integrated CLI after warming up the embedding model.

| Query | Cache Miss | Cache Hit |
|---|---:|---:|
| A former jail located on an island | 126.20 ms | 17.96 ms |
| Vilken planet har stora ringar? | 88.25 ms | 10.13 ms |
| Insects that produce honey | 121.50 ms | 12.73 ms |
| **Average** | **111.98 ms** | **13.61 ms** |

Caching reduced average search time by approximately
87.85%, corresponding to an 8.23x speedup.

Measurements include search coordination, Redis operations
and retrieval, but exclude CLI result rendering.

## Evaluation Limitations

- Small local datasets and hardware-dependent timings.
- No independent validation dataset for threshold selection.
- Filename-based labels do not measure chunk-level relevance
  or absolute retrieval recall.
- A fixed threshold cannot guarantee relevance.
- Alternative models and larger collections may require
  threshold re-evaluation.
- No controlled scalability or memory benchmarks.

See [Testing and Verification](testing.md) for automated
tests and end-to-end verification.