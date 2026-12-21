package org.stickman.cache;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.stickman.connection.RedisConnection;
import org.stickman.model.SearchResult;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.exceptions.JedisConnectionException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for cached search results in Redis.
 */
class CacheServiceTest {

    private RedisConnection redis;
    private CacheService cacheService;

    @BeforeEach
    void setUp() {
        redis = new RedisConnection();
        cacheService = new CacheService(redis.getClient());
    }

    @AfterEach
    void tearDown() {
        // Remove test data without affecting other Redis keys.
        redis.getClient().del(
                "cache:fulltext:cache-test",
                "cache:vector:cache-test"
        );
        redis.close();
    }

    @Test
    void testSaveAndGet() {
        List<SearchResult> results = List.of(
                new SearchResult(
                        "doc1", "java.txt",
                        "Java programming", 0.95, 0)
        );

        cacheService.save("vector", "cache-test", results);

        assertEquals(results,
                cacheService.get("vector", "cache-test"));
    }

    @Test
    void testCacheMiss() {
        redis.getClient().del("cache:vector:cache-test");

        assertNull(cacheService.get("vector", "cache-test"));
    }

    @Test
    void testEmptyResults() {
        cacheService.save("vector", "cache-test", List.of());

        assertEquals(List.of(),
                cacheService.get("vector", "cache-test"));
    }

    @Test
    void testSeparateSearchTypes() {
        cacheService.save("fulltext", "cache-test", List.of());
        redis.getClient().del("cache:vector:cache-test");

        assertNull(cacheService.get("vector", "cache-test"));
    }

    @Test
    void testCacheTTL() {
        cacheService.save("vector", "cache-test", List.of());

        // Verify that the cached result has an expiration time.
        long ttl = redis.getClient().ttl("cache:vector:cache-test");

        assertTrue(ttl > 0);
        assertTrue(ttl <= 300);
    }

    @Test
    void testInvalidate() {
        cacheService.save("fulltext", "cache-test", List.of());
        cacheService.save("vector", "cache-test", List.of());

        // Create temporary statistics and history data.
        redis.getClient().set("stats:cache-test", "5");
        redis.getClient().lpush("history:cache-test", "java");

        try {
            cacheService.invalidate();

            // Verify that cached search results are removed.
            assertNull(cacheService.get("fulltext", "cache-test"));
            assertNull(cacheService.get("vector", "cache-test"));

            // Verify that statistics and history remain unchanged.
            assertEquals("5",
                    redis.getClient().get("stats:cache-test"));

            assertEquals(List.of("java"),
                    redis.getClient().lrange("history:cache-test", 0, -1));
        } finally {
            // Remove temporary test data.
            redis.getClient().del(
                    "stats:cache-test",
                    "history:cache-test"
            );
        }
    }

    /**
     * Verifies that outdated cached results cannot be retrieved
     * until a failed invalidation has completed successfully.
     */
    @Test
    void testCacheReadRetriesFailedInvalidation() {
        FailingInvalidationCacheService failingCache =
                new FailingInvalidationCacheService(redis.getClient());

        failingCache.save("vector", "cache-test", List.of());

        failingCache.failOnDeletion = true;

        assertThrows(JedisConnectionException.class,
                failingCache::invalidate);

        // Verify that the outdated entry still exists in Redis.
        assertNotNull(redis.getClient().get(
                "cache:vector:cache-test"));

        // The outdated entry must not be returned.
        assertThrows(JedisConnectionException.class,
                () -> failingCache.get("vector", "cache-test"));

        // Simulate recovery of the invalidation operation.
        failingCache.failOnDeletion = false;

        assertNull(failingCache.get("vector", "cache-test"));
    }

    /**
     * Verifies that new results cannot be cached until
     * an incomplete invalidation has been retried successfully.
     */
    @Test
    void testCacheWriteRetriesFailedInvalidation() {
        FailingInvalidationCacheService failingCache =
                new FailingInvalidationCacheService(redis.getClient());

        failingCache.save("fulltext", "cache-test", List.of());

        failingCache.failOnDeletion = true;

        assertThrows(JedisConnectionException.class,
                failingCache::invalidate);

        List<SearchResult> freshResults = List.of(
                new SearchResult(
                        "doc2", "updated.txt",
                        "Updated content", 0.95, 0)
        );

        assertThrows(JedisConnectionException.class,
                () -> failingCache.save(
                        "vector", "cache-test", freshResults));

        // Simulate recovery of the invalidation operation.
        failingCache.failOnDeletion = false;

        failingCache.save("vector", "cache-test", freshResults);

        assertNull(failingCache.get("fulltext", "cache-test"));

        assertEquals(freshResults,
                failingCache.get("vector", "cache-test"));
    }

    /**
     * Test double used to simulate failures during cache invalidation.
     */
    private static class FailingInvalidationCacheService extends CacheService {

        private boolean failOnDeletion;

        FailingInvalidationCacheService(RedisClient client) {
            super(client);
        }

        @Override
        void deleteCachedResults() {
            if (failOnDeletion) {
                throw new JedisConnectionException(
                        "Simulated cache invalidation failure");
            }

            super.deleteCachedResults();
        }
    }
}