# 0005 - Use Cosine Similarity

## Status

Accepted

## Context

Vector search requires a similarity metric to compare
query embeddings with stored document embeddings.

## Decision

Use cosine similarity to rank search results based on
vector direction independently of vector magnitude.

## Consequences

- Provides a consistent similarity metric for ranking.
- Requires compatible, non-zero embedding vectors.
- Similarity scores do not represent relevance probabilities.