package org.stickman;

import org.stickman.cli.Menu;
import org.stickman.config.RedisConnection;
import org.stickman.service.*;

/**
 * Entry point of the application.
 */
public class Main {

    /**
     * Initializes Redis, creates the required services
     * and starts the CLI menu.
     */
    static void main() {
        RedisConnection redis = new RedisConnection();

        try {
            CacheService cacheService = new CacheService(redis.getClient());
            StatisticsService statisticsService = new StatisticsService(redis.getClient());
            SearchHistoryService searchHistoryService = new SearchHistoryService(redis.getClient());

            MockFullTextSearchService fullTextSearchService = new MockFullTextSearchService();
            MockVectorSearchService vectorSearchService = new MockVectorSearchService();

            SearchCoordinator searchCoordinator = new SearchCoordinator(
                    cacheService,
                    statisticsService,
                    searchHistoryService,
                    fullTextSearchService,
                    vectorSearchService
            );

            Menu menu = new Menu(
                    statisticsService,
                    searchHistoryService,
                    searchCoordinator
            );

            menu.run();

        } finally {
            redis.close();
        }
    }
}