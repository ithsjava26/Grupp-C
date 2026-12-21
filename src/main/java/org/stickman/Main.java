package org.stickman;

import org.stickman.cli.Menu;
import org.stickman.connection.RedisConnection;
import org.stickman.cache.CacheService;
import org.stickman.document.ImportCoordinator;
import org.stickman.tracking.StatisticsService;
import org.stickman.tracking.SearchHistoryService;
import org.stickman.mock.MockImportService;
import org.stickman.mock.MockFullTextSearchService;
import org.stickman.mock.MockVectorSearchService;
import org.stickman.search.SearchCoordinator;

/**
 * Entry point of the application.
 */
public class Main {

    /**
     * Initializes Redis, creates the required services
     * and coordinators, and starts the CLI menu.
     * Ensures that Redis resources are released when
     * the application terminates.
     */
    static void main() {
        RedisConnection redis = new RedisConnection();

        try {
            CacheService cacheService =
                    new CacheService(redis.getClient());

            StatisticsService statisticsService =
                    new StatisticsService(redis.getClient());

            SearchHistoryService searchHistoryService =
                    new SearchHistoryService(redis.getClient());

            // Temporary services until the actual implementations are integrated.
            MockImportService importService =
                    new MockImportService();

            MockFullTextSearchService fullTextSearchService =
                    new MockFullTextSearchService();

            MockVectorSearchService vectorSearchService =
                    new MockVectorSearchService();

            ImportCoordinator importCoordinator =
                    new ImportCoordinator(
                            importService::importPath,
                            cacheService
                    );

            SearchCoordinator searchCoordinator =
                    new SearchCoordinator(
                            cacheService,
                            statisticsService,
                            searchHistoryService,
                            fullTextSearchService,
                            vectorSearchService
                    );

            Menu menu = new Menu(
                    statisticsService,
                    searchHistoryService,
                    searchCoordinator,
                    importCoordinator
            );

            menu.run();

        } finally {
            redis.close();
        }
    }
}