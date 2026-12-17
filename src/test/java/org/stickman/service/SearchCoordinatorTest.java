
package org.stickman.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.stickman.config.RedisConnection;
import org.stickman.model.SearchResponse;
import org.stickman.model.SearchResult;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the search coordinator.
 */
class SearchCoordinatorTest {

    private static final String QUERY = "coordinator-test-java";
    private static final String HISTORY_KEY = "test:coordinator:history";
    private static final String STATS_PREFIX = "test:coordinator:stats:";

    private RedisConnection redis;
    private CacheService cacheService;
    private StatisticsService statisticsService;
    private SearchHistoryService searchHistoryService;
    private SearchCoordinator searchCoordinator;

    @BeforeEach
    void setUp() {
        redis = new RedisConnection();

        cacheService = new CacheService(redis.getClient());
        statisticsService = new StatisticsService(
                redis.getClient(), STATS_PREFIX);
        searchHistoryService = new SearchHistoryService(
                redis.getClient(), HISTORY_KEY);

        searchCoordinator = new SearchCoordinator(
                cacheService,
                statisticsService,
                searchHistoryService,
                new MockFullTextSearchService(),
                new MockVectorSearchService()
        );
    }

    @AfterEach
    void tearDown() {
        redis.getClient().del(
                "cache:fulltext:" + QUERY,
                "cache:vector:" + QUERY,
                HISTORY_KEY,
                STATS_PREFIX + "total",
                STATS_PREFIX + "hits",
                STATS_PREFIX + "misses"
        );

        redis.close();
    }

    @Test
    void testCacheMissThenCacheHit() {
        SearchResponse first = searchCoordinator.search("fulltext", QUERY);

        assertFalse(first.cacheHit());
        assertFalse(first.results().isEmpty());

        SearchResponse second = searchCoordinator.search("fulltext", QUERY);

        assertTrue(second.cacheHit());
        assertEquals(first.results(), second.results());

        assertEquals(2, statisticsService.getTotal());
        assertEquals(1, statisticsService.getHits());
        assertEquals(1, statisticsService.getMisses());
    }

    @Test
    void testSeparateCacheForSearchTypes() {
        SearchResponse fullText = searchCoordinator.search("fulltext", QUERY);
        SearchResponse vector = searchCoordinator.search("vector", QUERY);

        assertFalse(fullText.cacheHit());
        assertFalse(vector.cacheHit());

        assertNotEquals(
                fullText.results(),
                vector.results()
        );
    }

    @Test
    void testInvalidSearchDoesNotUpdateStatisticsOrHistory() {
        assertThrows(
                IllegalArgumentException.class,
                () -> searchCoordinator.search("invalid", QUERY)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> searchCoordinator.search("fulltext", " ")
        );

        assertEquals(0, statisticsService.getTotal());
        assertEquals(0, statisticsService.getHits());
        assertEquals(0, statisticsService.getMisses());
        assertTrue(searchHistoryService.getHistory().isEmpty());
    }

    @Test
    void testSearchHistoryIsUpdated() {
        searchCoordinator.search("fulltext", QUERY);
        searchCoordinator.search("vector", QUERY);

        assertEquals(
                java.util.List.of(
                        "vector:" + QUERY,
                        "fulltext:" + QUERY
                ),
                searchHistoryService.getHistory()
        );
    }

    @Test
    void testEmptySearchResultsAreCached() {
        MockFullTextSearchService emptySearchService =
                new MockFullTextSearchService() {
                    @Override
                    public List<SearchResult> fullTextSearch(String query) {
                        return List.of();
                    }
                };

        SearchCoordinator emptyCoordinator = new SearchCoordinator(
                cacheService,
                statisticsService,
                searchHistoryService,
                emptySearchService,
                new MockVectorSearchService()
        );

        SearchResponse first = emptyCoordinator.search("fulltext", QUERY);

        assertFalse(first.cacheHit());
        assertTrue(first.results().isEmpty());

        SearchResponse second = emptyCoordinator.search("fulltext", QUERY);

        assertTrue(second.cacheHit());
        assertTrue(second.results().isEmpty());

        assertEquals(1, statisticsService.getMisses());
        assertEquals(1, statisticsService.getHits());
    }

    @Test
    void testFailedSearchIsNotCached() {
        MockFullTextSearchService failingSearchService =
                new MockFullTextSearchService() {
                    @Override
                    public List<SearchResult> fullTextSearch(String query) {
                        throw new IllegalStateException("Simulated search failure");
                    }
                };

        SearchCoordinator failingCoordinator = new SearchCoordinator(
                cacheService,
                statisticsService,
                searchHistoryService,
                failingSearchService,
                new MockVectorSearchService()
        );

        assertThrows(
                IllegalStateException.class,
                () -> failingCoordinator.search("fulltext", QUERY)
        );

        assertNull(cacheService.get("fulltext", QUERY));

        assertEquals(1, statisticsService.getTotal());
        assertEquals(0, statisticsService.getHits());
        assertEquals(1, statisticsService.getMisses());

        assertEquals(
                List.of("fulltext:" + QUERY),
                searchHistoryService.getHistory()
        );
    }
}
