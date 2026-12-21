package org.stickman.document;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.stickman.model.ImportResult;
import org.stickman.connection.MongoConnection;
import org.stickman.chunking.ChunkRepository;
import org.stickman.chunking.ChunkService;
import org.stickman.embedding.ChunkEmbeddingService;
import org.stickman.embedding.EmbeddingService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests file importing, including supported formats,
 * missing files, empty files and invalid file types.
 */
class FileImportServiceTest {

    /**
     * Creates a file import service for validation tests.
     */
    private FileImportService createFileImportService(
            MongoConnection connection) {

        DocumentRepository documentRepository =
                new DocumentRepository(connection.getDatabase());

        ChunkRepository chunkRepository =
                new ChunkRepository(connection.getDatabase());

        ChunkEmbeddingService chunkEmbeddingService =
                new ChunkEmbeddingService(
                        new ChunkService(),
                        new EmbeddingService()
                );

        DocumentChunkTransactionService transactionService =
                new DocumentChunkTransactionService(
                        connection,
                        documentRepository,
                        chunkRepository,
                        chunkEmbeddingService
                );

        return new FileImportService(
                documentRepository,
                chunkRepository,
                transactionService
        );
    }

    @Test
    void shouldThrowExceptionWhenFileDoesNotExist() {

        try (MongoConnection connection =
                     new MongoConnection()) {

            FileImportService fileImportService =
                    createFileImportService(connection);

            Path path =
                    Path.of("missing-file.txt");

            assertThrows(
                    IllegalArgumentException.class,
                    () -> fileImportService.importFile(path)
            );
        }
    }

    @Test
    void shouldThrowExceptionForEmptyFile() throws IOException {

        try (MongoConnection connection =
                     new MongoConnection()) {

            FileImportService fileImportService =
                    createFileImportService(connection);

            Path tempFile =
                    Files.createTempFile(
                            "empty",
                            ".txt"
                    );

            try {

                assertThrows(
                        IllegalArgumentException.class,
                        () -> fileImportService.importFile(
                                tempFile
                        )
                );

            } finally {

                Files.deleteIfExists(tempFile);
            }
        }
    }

    @Test
    void shouldRejectUnsupportedFileType() throws IOException {

        try (MongoConnection connection =
                     new MongoConnection()) {

            FileImportService fileImportService =
                    createFileImportService(connection);

            Path tempFile =
                    Files.createTempFile(
                            "image",
                            ".jpg"
                    );

            Files.writeString(
                    tempFile,
                    "Not an image, but wrong extension"
            );

            try {

                assertThrows(
                        IllegalArgumentException.class,
                        () -> fileImportService.importFile(
                                tempFile
                        )
                );

            } finally {

                Files.deleteIfExists(tempFile);
            }
        }
    }

    @Test
    void shouldSkipUnsupportedFiles(@TempDir Path tempDir) throws IOException {

        Files.writeString(
                tempDir.resolve("image.jpg"),
                "Unsupported content"
        );

        try (MongoConnection connection = new MongoConnection()) {

            FileImportService service =
                    createFileImportService(connection);

            ImportResult result = service.importDirectory(tempDir);

            assertEquals(0, result.imported());
            assertEquals(0, result.updated());
            assertEquals(1, result.skipped());
            assertEquals(0, result.failed());

            assertTrue(result.errors().isEmpty());
        }
    }

    @Test
    void shouldHandleEmptyDirectory(@TempDir Path tempDir) {

        try (MongoConnection connection = new MongoConnection()) {

            FileImportService service =
                    createFileImportService(connection);

            ImportResult result = service.importDirectory(tempDir);

            assertEquals(0, result.imported());
            assertEquals(0, result.updated());
            assertEquals(0, result.skipped());
            assertEquals(0, result.failed());
            assertEquals(0, result.chunksCreated());

            assertTrue(result.errors().isEmpty());
        }
    }

    @Test
    void shouldRejectInvalidDirectory(@TempDir Path tempDir) {

        try (MongoConnection connection = new MongoConnection()) {

            FileImportService service =
                    createFileImportService(connection);

            Path invalidDirectory = tempDir.resolve("missing");

            assertThrows(
                    IllegalArgumentException.class,
                    () -> service.importDirectory(invalidDirectory)
            );
        }
    }

    @Test
    void shouldRejectInvalidImportPath(@TempDir Path tempDir) {

        try (MongoConnection connection = new MongoConnection()) {

            FileImportService service =
                    createFileImportService(connection);

            Path missingPath = tempDir.resolve("missing.txt");

            assertThrows(
                    IllegalArgumentException.class,
                    () -> service.importPath(missingPath)
            );
        }
    }

    @Test
    void shouldRejectNullImportPath() {

        try (MongoConnection connection = new MongoConnection()) {

            FileImportService service =
                    createFileImportService(connection);

            assertThrows(
                    IllegalArgumentException.class,
                    () -> service.importPath(null)
            );
        }
    }

}