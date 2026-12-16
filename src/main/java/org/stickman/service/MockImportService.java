package org.stickman.service;

import org.stickman.model.ImportResult;
import java.nio.file.Path;
import java.util.List;

/**
 * Temporary implementation of the import service.
 * Allows CLI development and testing before the actual
 * import service is integrated.
 */
public class MockImportService {

    /**
     * Simulates a successful import of one document and five chunks.
     * Does not perform any actual file processing or database operations.
     *
     * @param path the file or directory path, currently unused
     * @return a predefined import result
     */
    public ImportResult importPath(Path path) {
        return new ImportResult(
                1,
                0,
                0,
                0,
                5,
                List.of()
        );
    }
}