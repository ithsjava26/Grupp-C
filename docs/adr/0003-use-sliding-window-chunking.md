# 0003 - Use Sliding-Window Chunking

## Status

Accepted

## Context

Documents must be divided into smaller chunks for semantic
search while preserving context across chunk boundaries.

## Decision

Use word-based sliding-window chunking with 250 words
per chunk and 30 words of overlap (12%).

This provides a simple implementation without requiring
an external tokenizer.

## Consequences

- Overlap helps preserve context across chunk boundaries.
- Chunking is predictable and easy to test.
- Overlap increases storage and embedding generation.
- Word counts approximate rather than guarantee token counts.