package org.stickman.tracking;

import redis.clients.jedis.RedisClient;
import java.util.List;

/**
 * Manages persistent search history in Redis.
 * Stores recent search queries and their search types.
 */
public class SearchHistoryService {

    private final RedisClient client;
    private final String historyKey;

    private static final int MAX_HISTORY_SIZE = 20;

    /**
     * Initializes the service using the default history key.
     *
     * @param client the Redis client used for history operations
     */
    public SearchHistoryService(RedisClient client) {
        this(client, "history:searches");
    }

    /**
     * Initializes the service with a custom history key.
     * Allows integration tests to use an isolated Redis key.
     *
     * @param client the Redis client used for history operations
     * @param historyKey the Redis key used to store search history
     */
    public SearchHistoryService(RedisClient client, String historyKey) {
        this.client = client;
        this.historyKey = historyKey;
    }

    /**
     * Adds a search to the history and limits the list
     * to the most recent searches.
     *
     * @param searchType the type of search performed
     * @param query the search query
     */
    public void addSearch(String searchType, String query) {
        String entry = searchType + ":" + query;

        client.lpush(historyKey, entry);
        client.ltrim(historyKey, 0, MAX_HISTORY_SIZE - 1);
    }

    /**
     * Retrieves the stored search history in reverse chronological order.
     * Returns an empty list if no search history exists.
     *
     * @return the most recent search history entries
     */
    public List<String> getHistory() {
        return client.lrange(historyKey, 0, -1);
    }
}