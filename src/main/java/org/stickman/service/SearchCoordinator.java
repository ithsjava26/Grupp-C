package org.stickman.service;

import org.stickman.model.SearchResponse;
import org.stickman.model.SearchResult;

import java.util.List;

/**
 * Coordinates search execution, caching, statistics
 * and search history.
 */
public class SearchCoordinator {

    private final CacheService cacheService;
    private final StatisticsService statisticsService;
    private final SearchHistoryService searchHistoryService;

    private final MockFullTextSearchService fullTextSearchService;
    private final MockVectorSearchService vectorSearchService;

    /**
     * Initializes the coordinator with the required search
     * and Redis services.
     *
     * @param cacheService the search result cache
     * @param statisticsService the search statistics service
     * @param searchHistoryService the search history service
     * @param fullTextSearchService the full-text search service
     * @param vectorSearchService the vector search service
     */
    public SearchCoordinator(
            CacheService cacheService,
            StatisticsService statisticsService,
            SearchHistoryService searchHistoryService,
            MockFullTextSearchService fullTextSearchService,
            MockVectorSearchService vectorSearchService) {

        this.cacheService = cacheService;
        this.statisticsService = statisticsService;
        this.searchHistoryService = searchHistoryService;
        this.fullTextSearchService = fullTextSearchService;
        this.vectorSearchService = vectorSearchService;
    }

    /**
     * Executes a search using cached results when available.
     * Records valid search attempts in statistics and history.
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

        statisticsService.incrementTotal();
        searchHistoryService.addSearch(searchType, query);

        List<SearchResult> cachedResults = cacheService.get(searchType, query);

        if (cachedResults != null) {
            statisticsService.incrementHits();
            return new SearchResponse(cachedResults, true);
        }

        statisticsService.incrementMisses();

        List<SearchResult> results = switch (searchType) {
            case "fulltext" -> fullTextSearchService.fullTextSearch(query);
            case "vector" -> vectorSearchService.vectorSearch(query);
            default -> throw new IllegalArgumentException("Invalid search type.");
        };

        cacheService.save(searchType, query, results);

        return new SearchResponse(results, false);
    }
}