package org.stickman.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RedisConnectionTest {

    @Test
    void testConnection() {
        RedisConnection redis = new RedisConnection();

        try {
            assertEquals("PONG", redis.getClient().ping());
        } finally {
            redis.close();
        }
    }

    @Test
    void testSetAndGet() {
        RedisConnection redis = new RedisConnection();

        try {
            redis.getClient().set("test:connection", "Hello Redis!");

            assertEquals("Hello Redis!",
                    redis.getClient().get("test:connection"));
        } finally {
            redis.getClient().del("test:connection");
            redis.close();
        }
    }

    @Test
    void testTTL() throws InterruptedException {
        RedisConnection redis = new RedisConnection();

        try {
            redis.getClient().setex("test:ttl", 3, "Hello Redis!");

            assertEquals("Hello Redis!",
                    redis.getClient().get("test:ttl"));

            Thread.sleep(4000);

            assertNull(redis.getClient().get("test:ttl"));
        } finally {
            redis.getClient().del("test:ttl");
            redis.close();
        }
    }
}