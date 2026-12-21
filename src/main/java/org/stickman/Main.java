package org.stickman;

import org.stickman.cli.Menu;
import org.stickman.connection.RedisConnection;
import org.stickman.connection.MongoConnection;
import org.stickman.cache.CacheService;
import org.stickman.tracking.StatisticsService;
import org.stickman.tracking.SearchHistoryService;
import org.stickman.mock.MockFullTextSearchService;
import org.stickman.search.SearchCoordinator;
import org.stickman.search.VectorSearchService;
import org.stickman.chunking.ChunkRepository;
import org.stickman.embedding.EmbeddingService;

/**
 * Entry point of the application.
 */
public class Main {

    /**
     * Initializes database connections, creates the required services
     * and starts the CLI menu.
     * Ensures that database resources are released when
     * the application terminates.
     */
    static void main() {
        RedisConnection redis = new RedisConnection();

        try (MongoConnection mongo = new MongoConnection()) {
            CacheService cacheService = new CacheService(redis.getClient());
            StatisticsService statisticsService = new StatisticsService(redis.getClient());
            SearchHistoryService searchHistoryService = new SearchHistoryService(redis.getClient());

            ChunkRepository chunkRepository =
                    new ChunkRepository(mongo.getDatabase());

            EmbeddingService embeddingService = new EmbeddingService();

            VectorSearchService vectorSearchService = new VectorSearchService(
                    embeddingService,
                    chunkRepository
            );

            // Temporary full-text service until the actual implementation is integrated.
            MockFullTextSearchService fullTextSearchService =
                    new MockFullTextSearchService();

            SearchCoordinator searchCoordinator = new SearchCoordinator(
                    cacheService,
                    statisticsService,
                    searchHistoryService,
                    fullTextSearchService::fullTextSearch,
                    vectorSearchService::vectorSearch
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