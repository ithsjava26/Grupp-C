# 0008 - Use Redis Caching

## Status

Accepted

## Context

Repeated searches may perform unnecessary database queries
and embedding generation.

The application also requires persistent search statistics
and recent search history.

## Decision

Use Redis to cache search results with a TTL of 300 seconds.

Separate cache entries by search type and query.
Cache empty result lists, but do not cache failed searches.

Invalidate outdated search results following successful
document imports or updates.

Use Redis counters for statistics and a list limited
to the 20 most recent searches for search history.

Allow searches to continue when Redis operations fail.

MongoDB remains the source of truth.

## Consequences

- Repeated searches can avoid redundant processing.
- Cached results expire automatically.
- Statistics and search history persist independently of the cache.
- Failed Redis operations may temporarily affect statistics and history.
- Failed or interrupted cache invalidation may leave outdated search results.
- Redis introduces an additional service dependency.

Recovery from interrupted cache invalidation will be
addressed during final import integration.