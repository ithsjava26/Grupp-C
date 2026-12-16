package org.stickman.service;

import redis.clients.jedis.RedisClient;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.stickman.model.SearchResult;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.Set;

import java.util.List;

/**
 * Manages cached search results in Redis.
 * Responsible for storing, retrieving and invalidating
 * cached results.
 */
public class CacheService {

    private final RedisClient client;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final int TTL_SECONDS = 300;

    // Reuses the existing Redis client through dependency injection.
    public CacheService(RedisClient client) {
        this.client = client;
    }

    /**
     * Creates a cache key based on the search type and query.
     * Separates full-text and vector search results.
     */
    private String createKey(String searchType, String query) {
        return "cache:" + searchType + ":" + query;
    }

    /**
     * Stores search results in Redis with a limited lifetime.
     */
    public void save(String searchType, String query,
                     List<SearchResult> results) {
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
     */
    public List<SearchResult> get(String searchType, String query) {
        String key = createKey(searchType, query);
        String json = client.get(key);

        // A missing key indicates a cache miss.
        if (json == null) {
            return null;
        }

        try {
            return objectMapper.readValue(
                    json, new TypeReference<List<SearchResult>>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to deserialize search results.", e);
        }
    }

    /**
     * Removes all cached search results without affecting
     * search history or statistics.
     */
    public void invalidate() {
        Set<String> keys = client.keys("cache:*");

        if (!keys.isEmpty()) {
            client.del(keys.toArray(new String[0]));
        }
    }
}