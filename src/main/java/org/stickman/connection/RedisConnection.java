package org.stickman.connection;

import redis.clients.jedis.RedisClient;

/**
 * Manages the Redis client connection and its lifecycle.
 * Provides access to the client for services that interact with Redis.
 */
public class RedisConnection {

    private final RedisClient client;

    /**
     * Initializes the Redis client using the local Redis server
     * configured on port 6380.
     */
    public RedisConnection() {
        client = RedisClient.create("redis://localhost:6380");
    }

    /**
     * Returns the existing Redis client for reuse by other services.
     *
     * @return the shared Redis client
     */
    public RedisClient getClient() {
        return client;
    }

    /**
     * Closes the Redis client and releases its resources.
     */
    public void close() {
        client.close();
    }
}