package org.stickman.model;

import java.util.List;

/**
 * Represents the outcome of a search, including whether
 * the results were retrieved from the cache.
 *
 * @param results the search results
 * @param cacheHit whether the results were retrieved from Redis
 */
public record SearchResponse(
        List<SearchResult> results,
        boolean cacheHit
) {}