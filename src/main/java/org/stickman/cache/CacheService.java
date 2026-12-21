package org.stickman.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.stickman.model.SearchResult;
import redis.clients.jedis.RedisClient;

import java.util.List;
import java.util.Set;

/**
 * Manages cached search results in Redis.
 * Prevents outdated results from being used when
 * cache invalidation has not completed successfully.
 */
public class CacheService {

    private final RedisClient client;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final int TTL_SECONDS = 300;

    private boolean invalidationPending;

    /**
     * Initializes the cache service using an existing Redis client.
     *
     * @param client the Redis client used for cache operations
     */
    public CacheService(RedisClient client) {
        this.client = client;
    }

    /**
     * Creates a cache key based on the search type and query.
     * Separates full-text and vector search results.
     *
     * @param searchType the type of search
     * @param query the search query
     * @return the generated cache key
     */
    private String createKey(String searchType, String query) {
        return "cache:" + searchType + ":" + query;
    }

    /**
     * Stores search results in Redis with a limited lifetime.
     *
     * @param searchType the type of search
     * @param query the search query
     * @param results the search results to cache
     * @throws IllegalStateException if serialization fails
     * @throws redis.clients.jedis.exceptions.JedisException if Redis fails
     */
    public void save(String searchType, String query,
                     List<SearchResult> results) {
        ensureCacheIsValid();

        String key = createKey(searchType, query);

        try {
            String json = objectMapper.writeValueAsString(results);
            client.setex(key, TTL_SECONDS, json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to serialize search results.", e);
        }
    }

    /**
     * Retrieves cached search results.
     * Returns null if the cache key does not exist.
     * Rejects null lists and lists containing null results.
     *
     * @param searchType the type of search
     * @param query the search query
     * @return cached search results or null on a cache miss
     * @throws IllegalStateException if deserialization fails
     * or cached results contain invalid null values
     * @throws redis.clients.jedis.exceptions.JedisException if Redis fails
     */
    public List<SearchResult> get(String searchType, String query) {
        ensureCacheIsValid();

        String key = createKey(searchType, query);
        String json = client.get(key);

        // A missing key indicates a cache miss.
        if (json == null) {
            return null;
        }

        try {
            List<SearchResult> results = objectMapper.readValue(
                    json, new TypeReference<List<SearchResult>>() {});

            // Reject invalid cached results before they reach the CLI.
            if (results == null || results.contains(null)) {
                throw new IllegalStateException(
                        "Cached search results contain invalid data.");
            }

            return results;

        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to deserialize search results.", e);
        }
    }

    /**
     * Invalidates cached search results.
     * Keeps the invalidation pending if Redis operations fail.
     *
     * @throws redis.clients.jedis.exceptions.JedisException if Redis fails
     */
    public void invalidate() {
        invalidationPending = true;

        deleteCachedResults();

        invalidationPending = false;
    }

    /**
     * Removes all cached search results without affecting
     * search history or statistics.
     */
    void deleteCachedResults() {
        Set<String> keys = client.keys("cache:*");

        if (!keys.isEmpty()) {
            client.del(keys.toArray(new String[0]));
        }
    }

    /**
     * Retries incomplete cache invalidation before allowing
     * cached results to be retrieved or stored.
     */
    private void ensureCacheIsValid() {
        if (invalidationPending) {
            invalidate();
        }
    }
}