package org.stickman.service;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.bson.Document;
import org.stickman.documents.DocumentModel;
import org.stickman.documents.DocumentRepository;
import org.stickman.model.ImportResult;
import org.stickman.mongos.MongoConnection;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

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

    @Test
    void shouldImportDirectory(@TempDir Path tempDir) throws IOException {

        Files.writeString(
                tempDir.resolve("test.txt"),
                "Hello MongoDB"
        );

        Files.writeString(
                tempDir.resolve("guide.md"),
                "# MongoDB Guide"
        );

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            FileImportService service =
                    new FileImportService(repository);

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("documents");

            var paths = List.of(
                    tempDir.resolve("test.txt").toAbsolutePath().toString(),
                    tempDir.resolve("guide.md").toAbsolutePath().toString()
            );

            try {
                ImportResult result = service.importDirectory(tempDir);

                assertEquals(2, result.imported());
                assertEquals(0, result.updated());
                assertEquals(0, result.skipped());
                assertEquals(0, result.failed());
                assertEquals(0, result.chunksCreated());

                assertTrue(result.errors().isEmpty());

                assertEquals(
                        2,
                        collection.countDocuments(
                                Filters.in("filePath", paths)
                        )
                );

            } finally {
                collection.deleteMany(
                        Filters.in("filePath", paths)
                );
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

            FileImportService service = new FileImportService(
                    new DocumentRepository(connection.getDatabase())
            );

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

            FileImportService service = new FileImportService(
                    new DocumentRepository(connection.getDatabase())
            );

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

            FileImportService service = new FileImportService(
                    new DocumentRepository(connection.getDatabase())
            );

            Path invalidDirectory = tempDir.resolve("missing");

            assertThrows(
                    IllegalArgumentException.class,
                    () -> service.importDirectory(invalidDirectory)
            );
        }
    }

    @Test
    void shouldContinueWhenOneFileFails(@TempDir Path tempDir) throws IOException {

        Files.writeString(
                tempDir.resolve("valid.txt"),
                "Valid document"
        );

        Files.createFile(
                tempDir.resolve("empty.md")
        );

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            FileImportService service =
                    new FileImportService(repository);

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("documents");

            String filePath = tempDir.resolve("valid.txt")
                    .toAbsolutePath().toString();

            try {
                ImportResult result = service.importDirectory(tempDir);

                assertEquals(1, result.imported());
                assertEquals(0, result.updated());
                assertEquals(0, result.skipped());
                assertEquals(1, result.failed());
                assertEquals(0, result.chunksCreated());

                assertEquals(1, result.errors().size());

                assertTrue(
                        result.errors().getFirst().contains("empty.md")
                );

                assertEquals(
                        1,
                        collection.countDocuments(
                                Filters.eq("filePath", filePath)
                        )
                );

            } finally {
                collection.deleteMany(
                        Filters.eq("filePath", filePath)
                );
            }
        }
    }

    @Test
    void shouldImportPathAsFile(@TempDir Path tempDir) throws IOException {

        Path file = tempDir.resolve("test.txt");

        Files.writeString(file, "Test content");

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            FileImportService service =
                    new FileImportService(repository);

            try {
                ImportResult result = service.importPath(file);

                assertEquals(1, result.imported());
                assertEquals(0, result.failed());
                assertTrue(result.errors().isEmpty());

                DocumentModel found =
                        repository.findByFilePath(
                                file.toAbsolutePath().toString()
                        );

                assertNotNull(found);

            } finally {
                connection.getDatabase()
                        .getCollection("documents")
                        .deleteMany(
                                Filters.eq(
                                        "filePath",
                                        file.toAbsolutePath().toString()
                                )
                        );
            }
        }
    }

    @Test
    void shouldImportPathAsDirectory(@TempDir Path tempDir) throws IOException {

        Files.writeString(
                tempDir.resolve("first.txt"),
                "First document"
        );

        Files.writeString(
                tempDir.resolve("second.md"),
                "Second document"
        );

        try (MongoConnection connection = new MongoConnection()) {

            FileImportService service =
                    new FileImportService(
                            new DocumentRepository(connection.getDatabase())
                    );

            try {
                ImportResult result = service.importPath(tempDir);

                assertEquals(2, result.imported());
                assertEquals(0, result.failed());

            } finally {
                connection.getDatabase()
                        .getCollection("documents")
                        .deleteMany(
                                Filters.in(
                                        "filePath",
                                        List.of(
                                                tempDir.resolve("first.txt")
                                                        .toAbsolutePath().toString(),
                                                tempDir.resolve("second.md")
                                                        .toAbsolutePath().toString()
                                        )
                                )
                        );
            }
        }
    }

    @Test
    void shouldRejectInvalidImportPath(@TempDir Path tempDir) {

        try (MongoConnection connection = new MongoConnection()) {

            FileImportService service =
                    new FileImportService(
                            new DocumentRepository(connection.getDatabase())
                    );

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
                    new FileImportService(
                            new DocumentRepository(connection.getDatabase())
                    );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> service.importPath(null)
            );
        }
    }

    @Test
    void shouldSkipUnchangedFile(@TempDir Path tempDir) throws IOException {

        Path file = tempDir.resolve("duplicate.txt");

        Files.writeString(file, "Original content");

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            FileImportService service =
                    new FileImportService(repository);

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("documents");

            String filePath = file.toAbsolutePath()
                    .normalize()
                    .toString();

            try {
                ImportResult first = service.importPath(file);
                ImportResult second = service.importPath(file);

                assertEquals(1, first.imported());
                assertEquals(0, first.updated());
                assertEquals(0, first.skipped());

                assertEquals(0, second.imported());
                assertEquals(0, second.updated());
                assertEquals(1, second.skipped());

                assertEquals(
                        1,
                        collection.countDocuments(
                                Filters.eq("filePath", filePath)
                        )
                );

            } finally {
                collection.deleteMany(
                        Filters.eq("filePath", filePath)
                );
            }
        }
    }

    @Test
    void shouldUpdateModifiedFile(@TempDir Path tempDir) throws IOException {

        Path file = tempDir.resolve("updated.txt");

        Files.writeString(file, "Original content");

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            FileImportService service =
                    new FileImportService(repository);

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("documents");

            String filePath = file.toAbsolutePath()
                    .normalize()
                    .toString();

            try {
                ImportResult first = service.importPath(file);

                assertEquals(1, first.imported());

                DocumentModel original =
                        repository.findByFilePath(filePath);

                assertNotNull(original);

                String originalId = original.getId();
                String originalHash = original.getHash();

                // Modify the file content.
                Files.writeString(file, "Updated content");

                ImportResult second = service.importPath(file);

                assertEquals(0, second.imported());
                assertEquals(1, second.updated());
                assertEquals(0, second.skipped());

                DocumentModel updated =
                        repository.findByFilePath(filePath);

                assertNotNull(updated);

                assertEquals(
                        originalId,
                        updated.getId()
                );

                assertEquals(
                        "Updated content",
                        updated.getContent()
                );

                assertNotEquals(
                        originalHash,
                        updated.getHash()
                );

                assertEquals(
                        1,
                        collection.countDocuments(
                                Filters.eq("filePath", filePath)
                        )
                );

            } finally {
                collection.deleteMany(
                        Filters.eq("filePath", filePath)
                );
            }
        }
    }

    @Test
    void shouldImportDifferentFilesWithSameContent(@TempDir Path tempDir) throws IOException {

        Path first = tempDir.resolve("first.txt");
        Path second = tempDir.resolve("second.txt");

        Files.writeString(first, "Same content");
        Files.writeString(second, "Same content");

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            FileImportService service =
                    new FileImportService(repository);

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("documents");

            List<String> paths = List.of(
                    first.toAbsolutePath().normalize().toString(),
                    second.toAbsolutePath().normalize().toString()
            );

            try {
                ImportResult result = service.importPath(tempDir);

                assertEquals(2, result.imported());
                assertEquals(0, result.updated());
                assertEquals(0, result.skipped());

                DocumentModel firstDocument =
                        repository.findByFilePath(paths.get(0));

                DocumentModel secondDocument =
                        repository.findByFilePath(paths.get(1));

                assertNotNull(firstDocument);
                assertNotNull(secondDocument);

                assertNotEquals(
                        firstDocument.getId(),
                        secondDocument.getId()
                );

                assertEquals(
                        firstDocument.getHash(),
                        secondDocument.getHash()
                );

                assertEquals(
                        2,
                        collection.countDocuments(
                                Filters.in("filePath", paths)
                        )
                );

            } finally {
                collection.deleteMany(
                        Filters.in("filePath", paths)
                );
            }
        }
    }

    @Test
    void shouldCountUpdatedFilesInDirectory(@TempDir Path tempDir) throws IOException {

        Path first = tempDir.resolve("first.txt");
        Path second = tempDir.resolve("second.md");

        Files.writeString(first, "Original content");

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            FileImportService service =
                    new FileImportService(repository);

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("documents");

            List<String> paths = List.of(
                    first.toAbsolutePath().normalize().toString(),
                    second.toAbsolutePath().normalize().toString()
            );

            try {
                // Import the first file.
                ImportResult firstImport = service.importPath(first);

                assertEquals(1, firstImport.imported());

                // Modify the existing file.
                Files.writeString(first, "Updated content");

                // Create a new file.
                Files.writeString(second, "# New document");

                // Import the entire directory.
                ImportResult result = service.importDirectory(tempDir);

                assertEquals(1, result.imported());
                assertEquals(1, result.updated());
                assertEquals(0, result.skipped());
                assertEquals(0, result.failed());

                assertTrue(result.errors().isEmpty());

                assertEquals(
                        2,
                        collection.countDocuments(
                                Filters.in("filePath", paths)
                        )
                );

            } finally {
                collection.deleteMany(
                        Filters.in("filePath", paths)
                );
            }
        }
    }

}