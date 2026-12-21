package org.stickman.document;

import org.stickman.cache.CacheService;
import org.stickman.model.ImportResult;
import redis.clients.jedis.exceptions.JedisException;

import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Function;

/**
 * Coordinates file imports and search cache invalidation.
 * Invalidates cached results after document changes
 * or potentially uncertain import outcomes.
 */
public class ImportCoordinator {

    private final Function<Path, ImportResult> importService;
    private final CacheService cacheService;

    /**
     * Initializes the coordinator with the required import
     * and cache dependencies.
     *
     * @param importService the function responsible for importing files
     * @param cacheService the search result cache
     */
    public ImportCoordinator(
            Function<Path, ImportResult> importService,
            CacheService cacheService) {

        this.importService = Objects.requireNonNull(importService);
        this.cacheService = Objects.requireNonNull(cacheService);
    }

    /**
     * Imports a file or directory and invalidates cached search
     * results when documents change or the import outcome is uncertain.
     *
     * @param path the file or directory to import
     * @return the result of the import operation
     */
    public ImportResult importPath(Path path) {

        ImportResult result;

        try {
            result = importService.apply(path);
        } catch (IllegalArgumentException e) {
            // Invalid input is rejected before document storage.
            throw e;
        } catch (RuntimeException e) {
            // Storage may have completed before the failure was reported.
            invalidateCache();
            throw e;
        }

        if (result.imported() > 0
                || result.updated() > 0
                || result.failed() > 0) {

            invalidateCache();
        }

        return result;
    }

    /**
     * Attempts cache invalidation without hiding the outcome
     * of the import operation.
     * CacheService retries incomplete invalidation when needed.
     */
    private void invalidateCache() {
        try {
            cacheService.invalidate();
        } catch (JedisException e) {
            System.err.println(
                    "Warning: Failed to invalidate search cache."
            );
        }
    }
}