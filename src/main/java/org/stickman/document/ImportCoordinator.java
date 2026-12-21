package org.stickman.document;

import org.stickman.cache.CacheService;
import org.stickman.model.ImportResult;
import redis.clients.jedis.exceptions.JedisException;

import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Function;

/**
 * Coordinates file imports and search cache invalidation.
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
     * results if documents were successfully imported or updated.
     *
     * @param path the file or directory to import
     * @return the result of the import operation
     */
    public ImportResult importPath(Path path) {

        ImportResult result = importService.apply(path);

        if (result.imported() > 0 || result.updated() > 0) {
            try {
                cacheService.invalidate();
            } catch (JedisException e) {
                System.err.println(
                        "Warning: Failed to invalidate search cache."
                );
            }
        }

        return result;
    }
}