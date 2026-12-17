package org.stickman.service;

import org.junit.jupiter.api.Test;
import org.stickman.documents.DocumentModel;
import org.stickman.documents.DocumentRepository;
import org.stickman.mongos.MongoConnection;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests file importing, including supported formats,
 * missing files, empty files and invalid file types.
 */
class FileImportServiceTest {

    @Test
    void shouldImportTxtFile() throws IOException {

        try (MongoConnection connection =
                     new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase()
                    );

            FileImportService fileImportService =
                    new FileImportService(repository);

            Path tempFile =
                    Files.createTempFile(
                            "test",
                            ".txt"
                    );

            Files.writeString(
                    tempFile,
                    "Hello MongoDB"
            );

            String documentId =
                    fileImportService.importFile(
                            tempFile
                    );

            assertNotNull(documentId);

            DocumentModel found =
                    repository.findById(documentId);

            assertNotNull(found);

            assertEquals(
                    "Hello MongoDB",
                    found.getContent()
            );

            Files.deleteIfExists(tempFile);
        }
    }

    @Test
    void shouldImportMarkdownFile() throws IOException {

        try (MongoConnection connection =
                     new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase()
                    );

            FileImportService fileImportService =
                    new FileImportService(repository);

            Path tempFile =
                    Files.createTempFile(
                            "readme",
                            ".md"
                    );

            Files.writeString(
                    tempFile,
                    "# MongoDB Guide"
            );

            String documentId =
                    fileImportService.importFile(
                            tempFile
                    );

            assertNotNull(documentId);

            Files.deleteIfExists(tempFile);
        }
    }

    @Test
    void shouldThrowExceptionWhenFileDoesNotExist() {

        try (MongoConnection connection =
                     new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase()
                    );

            FileImportService fileImportService =
                    new FileImportService(repository);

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

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase()
                    );

            FileImportService fileImportService =
                    new FileImportService(repository);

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

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase()
                    );

            FileImportService fileImportService =
                    new FileImportService(repository);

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

}