package org.stickman.tracking;

import redis.clients.jedis.RedisClient;

/**
 * Manages persistent search statistics in Redis.
 * Tracks total searches, cache hits and cache misses.
 */
public class StatisticsService {

    private final RedisClient client;

    private final String totalKey;
    private final String hitsKey;
    private final String missesKey;

    /**
     * Initializes the service using the default statistics key prefix.
     *
     * @param client the Redis client used for statistics operations
     */
    public StatisticsService(RedisClient client) {
        this(client, "stats:");
    }

    /**
     * Initializes the service with a custom key prefix.
     * Allows integration tests to use isolated statistics keys.
     *
     * @param client the Redis client used for statistics operations
     * @param prefix the prefix used for Redis keys
     */
    public StatisticsService(RedisClient client, String prefix) {
        this.client = client;
        this.totalKey = prefix + "total";
        this.hitsKey = prefix + "hits";
        this.missesKey = prefix + "misses";
    }

    /**
     * Increments the total number of searches.
     */
    public void incrementTotal() {
        client.incr(totalKey);
    }

    /**
     * Increments the number of cache hits.
     */
    public void incrementHits() {
        client.incr(hitsKey);
    }

    /**
     * Increments the number of cache misses.
     */
    public void incrementMisses() {
        client.incr(missesKey);
    }

    /**
     * Retrieves the total number of searches.
     *
     * @return the total search count
     */
    public long getTotal() {
        return getCounter(totalKey);
    }

    /**
     * Retrieves the number of cache hits.
     *
     * @return the cache hit count
     */
    public long getHits() {
        return getCounter(hitsKey);
    }

    /**
     * Retrieves the number of cache misses.
     *
     * @return the cache miss count
     */
    public long getMisses() {
        return getCounter(missesKey);
    }

    /**
     * Calculates the percentage of searches resulting in a cache hit.
     * Returns zero if no searches have been performed.
     *
     * @return the cache hit rate as a percentage
     */
    public double getHitRate() {
        long total = getTotal();

        if (total == 0) {
            return 0.0;
        }

        return (double) getHits() / total * 100;
    }

    /**
     * Retrieves a counter from Redis.
     * Returns zero if the key does not exist.
     *
     * @param key the Redis key of the counter
     * @return the current counter value
     */
    private long getCounter(String key) {
        String value = client.get(key);

        return value == null ? 0 : Long.parseLong(value);
    }
}