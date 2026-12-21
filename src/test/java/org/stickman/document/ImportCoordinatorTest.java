package org.stickman.document;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.stickman.cache.CacheService;
import org.stickman.model.ImportResult;
import redis.clients.jedis.exceptions.JedisConnectionException;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for import coordination and cache invalidation.
 */
class ImportCoordinatorTest {

    private static final Path PATH = Path.of("test.txt");

    private RecordingCacheService cacheService;

    @BeforeEach
    void setUp() {
        cacheService = new RecordingCacheService();
    }

    /**
     * Verifies cache invalidation after importing a new document.
     */
    @Test
    void shouldInvalidateCacheAfterImport() {
        ImportResult result =
                new ImportResult(1, 0, 0, 0, 5, List.of());

        ImportCoordinator coordinator =
                new ImportCoordinator(path -> result, cacheService);

        assertEquals(result, coordinator.importPath(PATH));
        assertEquals(1, cacheService.invalidations);
    }

    /**
     * Verifies cache invalidation after updating a document.
     */
    @Test
    void shouldInvalidateCacheAfterUpdate() {
        ImportResult result =
                new ImportResult(0, 1, 0, 0, 5, List.of());

        ImportCoordinator coordinator =
                new ImportCoordinator(path -> result, cacheService);

        assertEquals(result, coordinator.importPath(PATH));
        assertEquals(1, cacheService.invalidations);
    }

    /**
     * Verifies that unchanged documents do not invalidate the cache.
     */
    @Test
    void shouldPreserveCacheWhenImportIsSkipped() {
        ImportResult result =
                new ImportResult(0, 0, 1, 0, 0, List.of());

        ImportCoordinator coordinator =
                new ImportCoordinator(path -> result, cacheService);

        assertEquals(result, coordinator.importPath(PATH));
        assertEquals(0, cacheService.invalidations);
    }

    /**
     * Verifies cache invalidation after a failed import
     * because the database outcome may be uncertain.
     */
    @Test
    void shouldInvalidateCacheWhenImportFails() {
        ImportResult result =
                new ImportResult(0, 0, 0, 1, 0,
                        List.of("Import failed"));

        ImportCoordinator coordinator =
                new ImportCoordinator(path -> result, cacheService);

        assertEquals(result, coordinator.importPath(PATH));
        assertEquals(1, cacheService.invalidations);
    }

    /**
     * Verifies cache invalidation after a partially successful import.
     */
    @Test
    void shouldInvalidateCacheAfterPartialSuccess() {
        ImportResult result =
                new ImportResult(1, 1, 1, 1, 10,
                        List.of("One file failed"));

        ImportCoordinator coordinator =
                new ImportCoordinator(path -> result, cacheService);

        assertEquals(result, coordinator.importPath(PATH));
        assertEquals(1, cacheService.invalidations);
    }

    /**
     * Verifies that unexpected import exceptions propagate
     * and trigger cache invalidation.
     */
    @Test
    void shouldInvalidateCacheAndPropagateImportException() {
        ImportCoordinator coordinator =
                new ImportCoordinator(path -> {
                    throw new IllegalStateException("Import failed");
                }, cacheService);

        assertThrows(IllegalStateException.class,
                () -> coordinator.importPath(PATH));

        assertEquals(1, cacheService.invalidations);
    }

    /**
     * Verifies that invalid input does not invalidate the cache.
     */
    @Test
    void shouldPreserveCacheWhenPathIsInvalid() {
        ImportCoordinator coordinator =
                new ImportCoordinator(path -> {
                    throw new IllegalArgumentException("Invalid path");
                }, cacheService);

        assertThrows(IllegalArgumentException.class,
                () -> coordinator.importPath(PATH));

        assertEquals(0, cacheService.invalidations);
    }

    /**
     * Verifies that a Redis failure does not hide a successful import.
     */
    @Test
    void shouldReturnImportResultWhenCacheInvalidationFails() {
        ImportResult result =
                new ImportResult(1, 0, 0, 0, 5, List.of());

        cacheService.failOnInvalidation = true;

        ImportCoordinator coordinator =
                new ImportCoordinator(path -> result, cacheService);

        assertEquals(result, coordinator.importPath(PATH));
        assertEquals(1, cacheService.invalidations);
    }

    /**
     * Test double that records invalidation attempts
     * without communicating with Redis.
     */
    private static class RecordingCacheService extends CacheService {

        private int invalidations;
        private boolean failOnInvalidation;

        RecordingCacheService() {
            super(null);
        }

        @Override
        public void invalidate() {
            invalidations++;

            if (failOnInvalidation) {
                throw new JedisConnectionException(
                        "Simulated Redis failure");
            }
        }
    }
}