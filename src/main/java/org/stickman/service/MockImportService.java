package org.stickman.service;

import org.stickman.model.ImportResult;
import java.nio.file.Path;
import java.util.List;

public class MockImportService {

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