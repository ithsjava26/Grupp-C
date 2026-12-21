package org.stickman.search;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.stickman.cache.CacheService;
import org.stickman.connection.RedisConnection;
import org.stickman.mock.MockFullTextSearchService;
import org.stickman.mock.MockVectorSearchService;
import org.stickman.model.SearchResponse;
import org.stickman.model.SearchResult;
import org.stickman.tracking.SearchHistoryService;
import org.stickman.tracking.StatisticsService;
import redis.clients.jedis.exceptions.JedisConnectionException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the search coordinator.
 * Verifies caching, statistics, search history
 * and recovery from Redis failures and invalid cached data.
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

        clearTestData();

        cacheService = new CacheService(redis.getClient());
        statisticsService = new StatisticsService(
                redis.getClient(), STATS_PREFIX);
        searchHistoryService = new SearchHistoryService(
                redis.getClient(), HISTORY_KEY);

        searchCoordinator = new SearchCoordinator(
                cacheService,
                statisticsService,
                searchHistoryService,
                new MockFullTextSearchService()::fullTextSearch,
                new MockVectorSearchService()::vectorSearch
        );
    }

    @AfterEach
    void tearDown() {
        try {
            clearTestData();
        } finally {
            redis.close();
        }
    }

    /**
     * Removes Redis keys belonging to this test class.
     */
    private void clearTestData() {
        redis.getClient().del(
                "cache:fulltext:" + QUERY,
                "cache:vector:" + QUERY,
                HISTORY_KEY,
                STATS_PREFIX + "total",
                STATS_PREFIX + "hits",
                STATS_PREFIX + "misses"
        );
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
                List.of(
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
                emptySearchService::fullTextSearch,
                new MockVectorSearchService()::vectorSearch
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
                        throw new IllegalStateException(
                                "Simulated search failure");
                    }
                };

        SearchCoordinator failingCoordinator = new SearchCoordinator(
                cacheService,
                statisticsService,
                searchHistoryService,
                failingSearchService::fullTextSearch,
                new MockVectorSearchService()::vectorSearch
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

    @Test
    void testSearchContinuesWhenCacheReadFails() {
        CacheService failingCacheService =
                new CacheService(redis.getClient()) {
                    @Override
                    public List<SearchResult> get(
                            String searchType, String query) {
                        throw new JedisConnectionException(
                                "Simulated cache read failure");
                    }
                };

        SearchCoordinator failingCoordinator = new SearchCoordinator(
                failingCacheService,
                statisticsService,
                searchHistoryService,
                new MockFullTextSearchService()::fullTextSearch,
                new MockVectorSearchService()::vectorSearch
        );

        SearchResponse response = assertDoesNotThrow(
                () -> failingCoordinator.search("fulltext", QUERY)
        );

        assertFalse(response.cacheHit());
        assertFalse(response.results().isEmpty());

        assertEquals(1, statisticsService.getTotal());
        assertEquals(0, statisticsService.getHits());
        assertEquals(0, statisticsService.getMisses());

        assertEquals(
                response.results(),
                cacheService.get("fulltext", QUERY)
        );
    }

    @Test
    void testSearchContinuesWhenCacheWriteFails() {
        CacheService failingCacheService =
                new CacheService(redis.getClient()) {
                    @Override
                    public void save(
                            String searchType,
                            String query,
                            List<SearchResult> results) {
                        throw new JedisConnectionException(
                                "Simulated cache write failure");
                    }
                };

        SearchCoordinator failingCoordinator = new SearchCoordinator(
                failingCacheService,
                statisticsService,
                searchHistoryService,
                new MockFullTextSearchService()::fullTextSearch,
                new MockVectorSearchService()::vectorSearch
        );

        SearchResponse response = assertDoesNotThrow(
                () -> failingCoordinator.search("fulltext", QUERY)
        );

        assertFalse(response.cacheHit());
        assertFalse(response.results().isEmpty());
        assertNull(cacheService.get("fulltext", QUERY));

        assertEquals(1, statisticsService.getTotal());
        assertEquals(1, statisticsService.getMisses());
    }

    @Test
    void testInvalidCachedJsonIsReplaced() {
        redis.getClient().setex(
                "cache:fulltext:" + QUERY,
                300,
                "invalid-json"
        );

        SearchResponse first = assertDoesNotThrow(
                () -> searchCoordinator.search("fulltext", QUERY)
        );

        assertFalse(first.cacheHit());
        assertFalse(first.results().isEmpty());
        assertEquals(0, statisticsService.getMisses());

        SearchResponse second = searchCoordinator.search("fulltext", QUERY);

        assertTrue(second.cacheHit());
        assertEquals(first.results(), second.results());
        assertEquals(1, statisticsService.getHits());
    }

    @Test
    void testCachedNullListIsReplaced() {
        redis.getClient().setex(
                "cache:fulltext:" + QUERY,
                300,
                "null"
        );

        SearchResponse first = assertDoesNotThrow(
                () -> searchCoordinator.search("fulltext", QUERY)
        );

        assertFalse(first.cacheHit());
        assertNotNull(first.results());
        assertFalse(first.results().isEmpty());

        assertEquals(0, statisticsService.getHits());
        assertEquals(0, statisticsService.getMisses());

        SearchResponse second = searchCoordinator.search("fulltext", QUERY);

        assertTrue(second.cacheHit());
        assertEquals(first.results(), second.results());

        assertEquals(2, statisticsService.getTotal());
        assertEquals(1, statisticsService.getHits());
    }

    @Test
    void testCachedNullResultIsReplaced() {
        redis.getClient().setex(
                "cache:fulltext:" + QUERY,
                300,
                "[null]"
        );

        SearchResponse first = assertDoesNotThrow(
                () -> searchCoordinator.search("fulltext", QUERY)
        );

        assertFalse(first.cacheHit());
        assertNotNull(first.results());
        assertFalse(first.results().isEmpty());
        assertTrue(first.results().stream().allMatch(
                result -> result != null));

        assertEquals(0, statisticsService.getHits());
        assertEquals(0, statisticsService.getMisses());

        SearchResponse second = searchCoordinator.search("fulltext", QUERY);

        assertTrue(second.cacheHit());
        assertEquals(first.results(), second.results());

        assertEquals(2, statisticsService.getTotal());
        assertEquals(1, statisticsService.getHits());
    }

    @Test
    void testSearchContinuesWhenTotalUpdateFails() {
        StatisticsService failingStatisticsService =
                new StatisticsService(redis.getClient(), STATS_PREFIX) {
                    @Override
                    public void incrementTotal() {
                        throw new JedisConnectionException(
                                "Simulated total update failure");
                    }
                };

        SearchCoordinator failingCoordinator = new SearchCoordinator(
                cacheService,
                failingStatisticsService,
                searchHistoryService,
                new MockFullTextSearchService()::fullTextSearch,
                new MockVectorSearchService()::vectorSearch
        );

        SearchResponse response = assertDoesNotThrow(
                () -> failingCoordinator.search("fulltext", QUERY)
        );

        assertFalse(response.cacheHit());
        assertFalse(response.results().isEmpty());

        assertEquals(0, statisticsService.getTotal());
        assertEquals(1, statisticsService.getMisses());

        assertEquals(
                List.of("fulltext:" + QUERY),
                searchHistoryService.getHistory()
        );
    }

    @Test
    void testCachedResultsAreReturnedWhenHitUpdateFails() {
        SearchResponse first = searchCoordinator.search("fulltext", QUERY);

        StatisticsService failingStatisticsService =
                new StatisticsService(redis.getClient(), STATS_PREFIX) {
                    @Override
                    public void incrementHits() {
                        throw new JedisConnectionException(
                                "Simulated hit update failure");
                    }
                };

        SearchCoordinator failingCoordinator = new SearchCoordinator(
                cacheService,
                failingStatisticsService,
                searchHistoryService,
                new MockFullTextSearchService()::fullTextSearch,
                new MockVectorSearchService()::vectorSearch
        );

        SearchResponse response = assertDoesNotThrow(
                () -> failingCoordinator.search("fulltext", QUERY)
        );

        assertTrue(response.cacheHit());
        assertEquals(first.results(), response.results());

        assertEquals(2, statisticsService.getTotal());
        assertEquals(0, statisticsService.getHits());
        assertEquals(1, statisticsService.getMisses());
    }

    @Test
    void testSearchContinuesWhenMissUpdateFails() {
        StatisticsService failingStatisticsService =
                new StatisticsService(redis.getClient(), STATS_PREFIX) {
                    @Override
                    public void incrementMisses() {
                        throw new JedisConnectionException(
                                "Simulated miss update failure");
                    }
                };

        SearchCoordinator failingCoordinator = new SearchCoordinator(
                cacheService,
                failingStatisticsService,
                searchHistoryService,
                new MockFullTextSearchService()::fullTextSearch,
                new MockVectorSearchService()::vectorSearch
        );

        SearchResponse response = assertDoesNotThrow(
                () -> failingCoordinator.search("fulltext", QUERY)
        );

        assertFalse(response.cacheHit());
        assertFalse(response.results().isEmpty());

        assertEquals(1, statisticsService.getTotal());
        assertEquals(0, statisticsService.getMisses());

        assertEquals(
                response.results(),
                cacheService.get("fulltext", QUERY)
        );
    }

    @Test
    void testSearchContinuesWhenHistoryUpdateFails() {
        SearchHistoryService failingHistoryService =
                new SearchHistoryService(redis.getClient(), HISTORY_KEY) {
                    @Override
                    public void addSearch(String searchType, String query) {
                        throw new JedisConnectionException(
                                "Simulated history update failure");
                    }
                };

        SearchCoordinator failingCoordinator = new SearchCoordinator(
                cacheService,
                statisticsService,
                failingHistoryService,
                new MockFullTextSearchService()::fullTextSearch,
                new MockVectorSearchService()::vectorSearch
        );

        SearchResponse response = assertDoesNotThrow(
                () -> failingCoordinator.search("fulltext", QUERY)
        );

        assertFalse(response.cacheHit());
        assertFalse(response.results().isEmpty());

        assertTrue(searchHistoryService.getHistory().isEmpty());
        assertEquals(1, statisticsService.getTotal());
        assertEquals(1, statisticsService.getMisses());

        assertEquals(
                response.results(),
                cacheService.get("fulltext", QUERY)
        );
    }
}