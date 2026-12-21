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
- Integrated cache performance remains to be evaluated.

The results are preliminary observations rather than
a controlled scalability benchmark.