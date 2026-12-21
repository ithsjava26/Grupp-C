# 0008 - Use Redis Caching

## Status

Accepted

## Context

Repeated searches may perform unnecessary database queries
and embedding generation.

The application also requires search statistics and history.

## Decision

Use Redis to cache search results with a TTL and invalidate
outdated results following successful document changes.

Use Redis counters and lists for statistics and recent
search history.

MongoDB remains the source of truth.

## Consequences

- Repeated searches can avoid redundant processing.
- Cached results expire automatically.
- Cache invalidation is required to prevent stale results.
- Redis introduces an additional service dependency.