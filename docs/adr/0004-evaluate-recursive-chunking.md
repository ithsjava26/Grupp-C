# 0004 - Evaluate Recursive Chunking

## Status

Rejected

## Context

Sliding-window chunking does not consider document structure
when determining chunk boundaries.

Recursive chunking was evaluated as a structure-aware alternative.

## Decision

Retain the sliding-window strategy defined in
[ADR 0003](0003-use-sliding-window-chunking.md).

The experiment did not demonstrate sufficient improvements
to justify the additional complexity.

One cross-language retrieval test produced an unexpected ranking.

See [Evaluation](../evaluation.md).

## Consequences

- The existing chunking implementation remains unchanged.
- Additional implementation complexity is avoided.
- Document structure is not explicitly considered.
- Recursive chunking may be reconsidered in future development.