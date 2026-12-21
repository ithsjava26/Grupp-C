package org.stickman;

import org.stickman.cli.Menu;
import org.stickman.connection.RedisConnection;
import org.stickman.connection.MongoConnection;
import org.stickman.cache.CacheService;
import org.stickman.document.ImportCoordinator;
import org.stickman.document.DocumentRepository;
import org.stickman.document.DocumentChunkTransactionService;
import org.stickman.document.FileImportService;
import org.stickman.tracking.StatisticsService;
import org.stickman.tracking.SearchHistoryService;
import org.stickman.mock.MockFullTextSearchService;
import org.stickman.search.SearchCoordinator;
import org.stickman.search.VectorSearchService;
import org.stickman.chunking.ChunkRepository;
import org.stickman.chunking.ChunkService;
import org.stickman.embedding.EmbeddingService;
import org.stickman.embedding.ChunkEmbeddingService;
import redis.clients.jedis.exceptions.JedisException;

/**
 * Entry point of the application.
 */
public class Main {

    /**
     * Initializes database connections, creates the required services
     * and coordinators, and starts the CLI menu.
     * Ensures that database resources are released when
     * the application terminates.
     */
    static void main() {
        RedisConnection redis = new RedisConnection();

        try (MongoConnection mongo = new MongoConnection()) {
            CacheService cacheService =
                    new CacheService(redis.getClient());

            // Discard potentially outdated cache entries after a previous interruption.
            try {
                cacheService.invalidate();
            } catch (JedisException e) {
                System.err.println(
                        "Warning: Startup cache invalidation failed."
                );
            }

            StatisticsService statisticsService =
                    new StatisticsService(redis.getClient());

            SearchHistoryService searchHistoryService =
                    new SearchHistoryService(redis.getClient());

            DocumentRepository documentRepository =
                    new DocumentRepository(mongo.getDatabase());

            ChunkRepository chunkRepository =
                    new ChunkRepository(mongo.getDatabase());

            EmbeddingService embeddingService =
                    new EmbeddingService();

            ChunkService chunkService =
                    new ChunkService();

            ChunkEmbeddingService chunkEmbeddingService =
                    new ChunkEmbeddingService(
                            chunkService,
                            embeddingService
                    );

            DocumentChunkTransactionService transactionService =
                    new DocumentChunkTransactionService(
                            mongo,
                            documentRepository,
                            chunkRepository,
                            chunkEmbeddingService
                    );

            FileImportService importService =
                    new FileImportService(
                            documentRepository,
                            chunkRepository,
                            transactionService
                    );

            VectorSearchService vectorSearchService =
                    new VectorSearchService(
                            embeddingService,
                            chunkRepository
                    );

            // Temporary full-text service until the actual implementation is integrated.
            MockFullTextSearchService fullTextSearchService =
                    new MockFullTextSearchService();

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
                            fullTextSearchService::fullTextSearch,
                            vectorSearchService::vectorSearch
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