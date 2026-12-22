# ADR 0010: Introduce a Minimum Similarity Threshold

## Status

Accepted

## Context

Exhaustive vector search returned up to five chunks
regardless of their similarity scores, resulting in
irrelevant results for unrelated queries.

## Decision

Apply a minimum cosine similarity threshold of 0.28
before ranking and limiting vector search results.

Retain the maximum of five results.

The threshold was selected through evaluation using
EmbeddingGemma and the project's multilingual demo dataset.

## Consequences

- Reduced retrieval of irrelevant chunks.
- Searches can return fewer than five results or no results.
- Some potentially relevant chunks may be excluded.
- Irrelevant results may still exceed the threshold.
- Changing the embedding model may require threshold
  re-evaluation.

See [Evaluation](../evaluation.md) for threshold comparison,
selection rationale and observed limitations.