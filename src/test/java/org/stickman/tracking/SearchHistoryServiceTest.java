package org.stickman.tracking;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.stickman.connection.RedisConnection;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the search history service.
 * Requires a running local Redis server.
 */
class SearchHistoryServiceTest {

    private RedisConnection redis;
    private SearchHistoryService historyService;

    private static final String TEST_KEY = "test:history:searches";

    /**
     * Initializes the Redis connection and clears the test history.
     */
    @BeforeEach
    void setUp() {
        redis = new RedisConnection();
        historyService = new SearchHistoryService(
                redis.getClient(), TEST_KEY);
        redis.getClient().del(TEST_KEY);
    }

    /**
     * Removes test history and closes the Redis connection.
     */
    @AfterEach
    void tearDown() {
        redis.getClient().del(TEST_KEY);
        redis.close();
    }

    /**
     * Verifies that missing history returns an empty list.
     */
    @Test
    void testEmptyHistory() {
        assertTrue(historyService.getHistory().isEmpty());
    }

    /**
     * Verifies that a search can be stored and retrieved.
     */
    @Test
    void testAddSearch() {
        historyService.addSearch("fulltext", "Java");

        assertEquals(
                List.of("fulltext:Java"),
                historyService.getHistory()
        );
    }

    /**
     * Verifies that the most recent search appears first.
     */
    @Test
    void testHistoryOrder() {
        historyService.addSearch("fulltext", "Java");
        historyService.addSearch("vector", "Redis");

        assertEquals(
                List.of("vector:Redis", "fulltext:Java"),
                historyService.getHistory()
        );
    }

    /**
     * Verifies that only the 20 most recent searches are retained.
     */
    @Test
    void testHistoryLimit() {
        for (int i = 1; i <= 25; i++) {
            historyService.addSearch("fulltext", "Query " + i);
        }

        List<String> history = historyService.getHistory();

        assertEquals(20, history.size());
        assertEquals("fulltext:Query 25", history.getFirst());
        assertEquals("fulltext:Query 6", history.getLast());
    }

    /**
     * Verifies that queries containing colons are preserved.
     */
    @Test
    void testQueryWithColon() {
        historyService.addSearch("vector", "Java: Collections");

        assertEquals(
                List.of("vector:Java: Collections"),
                historyService.getHistory()
        );
    }
}