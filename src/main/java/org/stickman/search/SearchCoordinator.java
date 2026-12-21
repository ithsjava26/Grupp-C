package org.stickman.search;

import org.stickman.model.SearchResponse;
import org.stickman.model.SearchResult;
import org.stickman.cache.CacheService;
import org.stickman.tracking.StatisticsService;
import org.stickman.tracking.SearchHistoryService;
import redis.clients.jedis.exceptions.JedisException;

import java.util.List;
import java.util.function.Function;

/**
 * Coordinates search execution, caching, statistics
 * and search history.
 * Allows searches to continue when Redis operations fail.
 */
public class SearchCoordinator {

    private final CacheService cacheService;
    private final StatisticsService statisticsService;
    private final SearchHistoryService searchHistoryService;

    private final Function<String, List<SearchResult>> fullTextSearchService;
    private final Function<String, List<SearchResult>> vectorSearchService;

    /**
     * Initializes the coordinator with the required search
     * functions and Redis services.
     *
     * @param cacheService the search result cache
     * @param statisticsService the search statistics service
     * @param searchHistoryService the search history service
     * @param fullTextSearchService the function performing full-text searches
     * @param vectorSearchService the function performing vector searches
     */
    public SearchCoordinator(
            CacheService cacheService,
            StatisticsService statisticsService,
            SearchHistoryService searchHistoryService,
            Function<String, List<SearchResult>> fullTextSearchService,
            Function<String, List<SearchResult>> vectorSearchService) {

        this.cacheService = cacheService;
        this.statisticsService = statisticsService;
        this.searchHistoryService = searchHistoryService;
        this.fullTextSearchService = fullTextSearchService;
        this.vectorSearchService = vectorSearchService;
    }

    /**
     * Executes a search using cached results when available.
     * Attempts to record valid searches in statistics and history.
     * Continues without Redis if cache, statistics or history
     * operations fail.
     *
     * @param searchType the type of search (fulltext or vector)
     * @param query the search query
     * @return the search results and cache hit status
     * @throws IllegalArgumentException if the search type or query is invalid
     * @throws IllegalStateException if the search execution fails
     */
    public SearchResponse search(String searchType, String query) {

        if (!"fulltext".equals(searchType) && !"vector".equals(searchType)) {
            throw new IllegalArgumentException("Invalid search type.");
        }

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Search query cannot be empty.");
        }

        try {
            statisticsService.incrementTotal();
        } catch (JedisException e) {
            System.err.println("Warning: Failed to update total searches.");
        }

        try {
            searchHistoryService.addSearch(searchType, query);
        } catch (JedisException e) {
            System.err.println("Warning: Failed to update search history.");
        }

        List<SearchResult> cachedResults = null;
        boolean cacheReadSuccessful = false;

        try {
            cachedResults = cacheService.get(searchType, query);
            cacheReadSuccessful = true;
        } catch (JedisException | IllegalStateException e) {
            System.err.println("Warning: Failed to read cached search results.");
        }

        if (cachedResults != null) {
            try {
                statisticsService.incrementHits();
            } catch (JedisException e) {
                System.err.println("Warning: Failed to update cache hits.");
            }

            return new SearchResponse(cachedResults, true);
        }

        // Only record a cache miss if the cache lookup succeeded.
        if (cacheReadSuccessful) {
            try {
                statisticsService.incrementMisses();
            } catch (JedisException e) {
                System.err.println("Warning: Failed to update cache misses.");
            }
        }

        List<SearchResult> results = switch (searchType) {
            case "fulltext" -> fullTextSearchService.apply(query);
            case "vector" -> vectorSearchService.apply(query);
            default -> throw new IllegalArgumentException("Invalid search type.");
        };

        try {
            cacheService.save(searchType, query, results);
        } catch (JedisException | IllegalStateException e) {
            System.err.println("Warning: Failed to cache search results.");
        }

        return new SearchResponse(results, false);
    }
}