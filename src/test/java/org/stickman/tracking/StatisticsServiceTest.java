package org.stickman.tracking;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.stickman.connection.RedisConnection;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the statistics service.
 * Requires a running local Redis server.
 */
class StatisticsServiceTest {

    private RedisConnection redis;
    private StatisticsService statisticsService;

    /**
     * Initializes the Redis connection and resets the test counters.
     */
    @BeforeEach
    void setUp() {
        redis = new RedisConnection();
        statisticsService = new StatisticsService(redis.getClient(), "test:stats:");
        resetCounters();
    }

    /**
     * Removes test data and closes the Redis connection.
     */
    @AfterEach
    void tearDown() {
        resetCounters();
        redis.close();
    }

    /**
     * Removes only the isolated test statistics counters from Redis.
     */
    private void resetCounters() {
        redis.getClient().del(
                "test:stats:total",
                "test:stats:hits",
                "test:stats:misses"
        );
    }

    /**
     * Verifies that missing counters return zero.
     */
    @Test
    void testMissingCounters() {
        assertEquals(0, statisticsService.getTotal());
        assertEquals(0, statisticsService.getHits());
        assertEquals(0, statisticsService.getMisses());
    }

    /**
     * Verifies that the total search counter increments correctly.
     */
    @Test
    void testIncrementTotal() {
        statisticsService.incrementTotal();
        statisticsService.incrementTotal();

        assertEquals(2, statisticsService.getTotal());
    }

    /**
     * Verifies that the cache hit counter increments correctly.
     */
    @Test
    void testIncrementHits() {
        statisticsService.incrementHits();

        assertEquals(1, statisticsService.getHits());
    }

    /**
     * Verifies that the cache miss counter increments correctly.
     */
    @Test
    void testIncrementMisses() {
        statisticsService.incrementMisses();

        assertEquals(1, statisticsService.getMisses());
    }

    /**
     * Verifies that the cache hit rate is calculated correctly.
     */
    @Test
    void testHitRate() {
        for (int i = 0; i < 4; i++) {
            statisticsService.incrementTotal();
        }

        for (int i = 0; i < 3; i++) {
            statisticsService.incrementHits();
        }

        statisticsService.incrementMisses();

        assertEquals(75.0, statisticsService.getHitRate(), 0.001);
    }

    /**
     * Verifies that the hit rate is zero when no searches exist.
     */
    @Test
    void testHitRateWithoutSearches() {
        assertEquals(0.0, statisticsService.getHitRate());
    }
}