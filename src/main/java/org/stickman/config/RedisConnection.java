package org.stickman.config;

import redis.clients.jedis.RedisClient;

public class RedisConnection {

    private final RedisClient client;

    public RedisConnection() {
        client = RedisClient.create("redis://localhost:6380");
    }

    public RedisClient getClient() {
        return client;
    }

    public void close() {
        client.close();
    }
}