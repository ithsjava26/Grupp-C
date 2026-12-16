package org.stickman.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.stickman.config.RedisConnection;
import org.stickman.model.SearchResult;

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
}