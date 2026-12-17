package org.stickman;

import org.stickman.cli.Menu;
import org.stickman.config.RedisConnection;
import org.stickman.service.StatisticsService;
import org.stickman.service.SearchHistoryService;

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
            StatisticsService statisticsService =
                    new StatisticsService(redis.getClient());

            SearchHistoryService searchHistoryService =
                    new SearchHistoryService(redis.getClient());

            Menu menu = new Menu(statisticsService, searchHistoryService);
            menu.run();
        } finally {
            redis.close();
        }
    }
}