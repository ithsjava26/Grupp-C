package org.stickman;

import org.stickman.cli.Menu;
import org.stickman.config.RedisConnection;
import org.stickman.service.StatisticsService;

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

            Menu menu = new Menu(statisticsService);
            menu.run();
        } finally {
            redis.close();
        }
    }
}