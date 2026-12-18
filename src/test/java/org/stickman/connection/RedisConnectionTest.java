package org.stickman.connection;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Integration tests for the Redis connection.
 * Requires a running local Redis server.
 */
class RedisConnectionTest {

    /**
     * Verifies that the Redis server is reachable
     * and responds correctly to a ping request.
     */
    @Test
    void testConnection() {
        RedisConnection redis = new RedisConnection();

        try {
            assertEquals("PONG", redis.getClient().ping());
        } finally {
            redis.close();
        }
    }

    /**
     * Verifies that values can be stored in Redis
     * and retrieved using their corresponding keys.
     */
    @Test
    void testSetAndGet() {
        RedisConnection redis = new RedisConnection();

        try {
            redis.getClient().set("test:connection", "Hello Redis!");

            assertEquals("Hello Redis!",
                    redis.getClient().get("test:connection"));
        } finally {
            // Remove temporary test data and release resources.
            redis.getClient().del("test:connection");
            redis.close();
        }
    }

    /**
     * Verifies that Redis automatically expires keys
     * after their configured Time To Live (TTL).
     */
    @Test
    void testTTL() throws InterruptedException {
        RedisConnection redis = new RedisConnection();

        try {
            // Store a value with a lifetime of three seconds.
            redis.getClient().setex("test:ttl", 3, "Hello Redis!");

            assertEquals("Hello Redis!",
                    redis.getClient().get("test:ttl"));

            // Wait longer than the configured TTL.
            Thread.sleep(4000);

            assertNull(redis.getClient().get("test:ttl"));
        } finally {
            // Ensure test data is removed even if the test fails.
            redis.getClient().del("test:ttl");
            redis.close();
        }
    }
}