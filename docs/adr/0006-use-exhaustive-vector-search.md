# 0006 - Use Exhaustive Vector Search

## Status

Accepted

## Context

The application must retrieve and rank semantically
similar document chunks stored in MongoDB.

## Decision

Retrieve stored chunks and calculate cosine similarity
against each compatible embedding in Java.

Return the five highest-ranking results.

Exhaustive search was selected for its simplicity and
suitability for the expected dataset size.

## Consequences

- No additional vector indexing infrastructure is required.
- Ranking is straightforward to implement and verify.
- All stored chunks must be loaded into memory.
- Search cost increases with the number of stored chunks.