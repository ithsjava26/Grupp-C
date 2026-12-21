# 0002 - Select EmbeddingGemma

## Status

Accepted

## Context

Semantic search requires a locally hosted embedding model
supporting both Swedish and English.

## Decision

Use EmbeddingGemma through Ollama as the default embedding model.

The model was selected for its multilingual capabilities,
relatively low resource requirements and 768-dimensional vectors.

Initial similarity tests supported the selection.

See [Evaluation](../evaluation.md).

## Consequences

- Local embedding generation without external AI services.
- Supports multilingual semantic retrieval.
- Model selection remains configurable.
- Changing models requires regenerating embeddings
  and invalidating outdated cached results.