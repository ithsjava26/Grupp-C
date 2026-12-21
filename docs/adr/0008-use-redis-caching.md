# 0008 - Use Redis Caching

## Status

Accepted

## Context

Repeated searches may perform unnecessary database queries
and embedding generation.

The application also requires persistent search statistics
and recent search history.

Cache invalidation must account for interrupted imports
and temporary Redis failures.

## Decision

Use Redis to cache search results with a TTL of 300 seconds.

Separate cache entries by search type and query.
Cache empty result lists, but do not cache failed searches.

Invalidate cached search results following successful
document imports, updates or potentially uncertain import outcomes.

Retry incomplete cache invalidation before allowing cached
results to be retrieved or stored.

Invalidate cached search results at application startup
to recover from previous interruptions.

Use Redis counters for statistics and a list limited
to the 20 most recent searches for search history.

Allow searches to continue when Redis operations fail.

MongoDB remains the source of truth.

## Consequences

- Repeated searches can avoid redundant processing.
- Cached results expire automatically.
- Statistics and search history persist independently of the cache.
- Startup invalidation prevents cache reuse between application sessions.
- Failed invalidation is retried before subsequent cache operations.
- Uncertain import outcomes may cause unnecessary cache invalidation.
- Failed Redis operations may temporarily affect statistics and history.
- Redis introduces an additional service dependency.

The recovery strategy assumes a single active CLI instance
and does not provide distributed cache synchronization.