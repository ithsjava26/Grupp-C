package org.stickman.document;

import com.mongodb.client.MongoDatabase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.stickman.chunking.ChunkRepository;
import org.stickman.chunking.ChunkService;
import org.stickman.connection.MongoConnection;
import org.stickman.embedding.ChunkEmbeddingService;
import org.stickman.embedding.EmbeddingService;
import org.stickman.model.Chunk;
import org.stickman.model.ImportResult;
import org.bson.Document;
import org.stickman.util.HashUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for file importing with MongoDB
 * transactions and Ollama embedding generation.
 */
class FileImportServiceIT {

    /**
     * Creates a file import service using the test database.
     */
    private FileImportService createFileImportService(
            MongoConnection connection,
            MongoDatabase database) {

        DocumentRepository documentRepository =
                new DocumentRepository(database);

        ChunkRepository chunkRepository =
                new ChunkRepository(database);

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

    /**
     * Creates a unique database for each integration test.
     */
    private MongoDatabase createTestDatabase(MongoConnection connection) {

        return connection.getClient().getDatabase(
                "file_import_test_" +
                        UUID.randomUUID().toString()
                                .replace("-", "")
        );
    }

    /**
     * Verifies that importing a text file stores
     * the document and its embedded chunks.
     */
    @Test
    void shouldImportTxtFile(@TempDir Path tempDir) throws IOException {

        try (MongoConnection connection = new MongoConnection()) {

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                FileImportService service =
                        createFileImportService(connection, database);

                DocumentRepository repository =
                        new DocumentRepository(database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                Path file = tempDir.resolve("test.txt");
                Files.writeString(file, "Hello MongoDB");

                String documentId = service.importFile(file);

                assertNotNull(documentId);

                DocumentModel found =
                        repository.findById(documentId);

                assertNotNull(found);
                assertEquals("Hello MongoDB", found.getContent());

                List<Chunk> chunks =
                        chunkRepository.findByDocumentId(documentId);

                assertFalse(chunks.isEmpty());

                assertTrue(chunks.stream().allMatch(
                        chunk -> documentId.equals(chunk.documentId())
                ));

                assertTrue(chunks.stream().allMatch(
                        chunk -> chunk.embedding() != null
                                && chunk.embedding().length > 0
                ));

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that Markdown files can be imported.
     */
    @Test
    void shouldImportMarkdownFile(@TempDir Path tempDir) throws IOException {

        try (MongoConnection connection = new MongoConnection()) {

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                FileImportService service =
                        createFileImportService(connection, database);

                DocumentRepository repository =
                        new DocumentRepository(database);

                Path file = tempDir.resolve("readme.md");

                Files.writeString(file, "# MongoDB Guide");

                String documentId = service.importFile(file);

                assertNotNull(documentId);

                DocumentModel found =
                        repository.findById(documentId);

                assertNotNull(found);
                assertEquals("# MongoDB Guide", found.getContent());

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that importing a directory stores
     * all supported files and their chunks.
     */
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

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                FileImportService service =
                        createFileImportService(connection, database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                ImportResult result =
                        service.importDirectory(tempDir);

                assertEquals(2, result.imported());
                assertEquals(0, result.updated());
                assertEquals(0, result.skipped());
                assertEquals(0, result.failed());

                assertTrue(result.errors().isEmpty());

                assertEquals(
                        2,
                        database.getCollection("documents")
                                .countDocuments()
                );

                List<Chunk> chunks = chunkRepository.findAll();

                assertFalse(chunks.isEmpty());

                assertEquals(
                        chunks.size(),
                        result.chunksCreated()
                );

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that a failed file does not prevent
     * other files from being imported.
     */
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

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                FileImportService service =
                        createFileImportService(connection, database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                ImportResult result =
                        service.importDirectory(tempDir);

                assertEquals(1, result.imported());
                assertEquals(0, result.updated());
                assertEquals(0, result.skipped());
                assertEquals(1, result.failed());

                assertEquals(1, result.errors().size());

                assertTrue(
                        result.errors().getFirst().contains("empty.md")
                );

                assertEquals(
                        1,
                        database.getCollection("documents")
                                .countDocuments()
                );

                assertEquals(
                        chunkRepository.findAll().size(),
                        result.chunksCreated()
                );

                assertTrue(result.chunksCreated() > 0);

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that importPath imports a single file.
     */
    @Test
    void shouldImportPathAsFile(@TempDir Path tempDir) throws IOException {

        Path file = tempDir.resolve("test.txt");
        Files.writeString(file, "Test content");

        try (MongoConnection connection = new MongoConnection()) {

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                FileImportService service =
                        createFileImportService(connection, database);

                DocumentRepository repository =
                        new DocumentRepository(database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                ImportResult result = service.importPath(file);

                assertEquals(1, result.imported());
                assertEquals(0, result.failed());
                assertTrue(result.errors().isEmpty());

                DocumentModel found =
                        repository.findByFilePath(
                                file.toAbsolutePath()
                                        .normalize()
                                        .toString()
                        );

                assertNotNull(found);

                assertEquals(
                        chunkRepository.findByDocumentId(
                                found.getId()
                        ).size(),
                        result.chunksCreated()
                );

                assertTrue(result.chunksCreated() > 0);

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that importPath imports a directory.
     */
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

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                FileImportService service =
                        createFileImportService(connection, database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                ImportResult result = service.importPath(tempDir);

                assertEquals(2, result.imported());
                assertEquals(0, result.failed());

                assertEquals(
                        2,
                        database.getCollection("documents")
                                .countDocuments()
                );

                assertEquals(
                        chunkRepository.findAll().size(),
                        result.chunksCreated()
                );

                assertTrue(result.chunksCreated() > 0);

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that unchanged files are skipped
     * without creating additional chunks.
     */
    @Test
    void shouldSkipUnchangedFile(@TempDir Path tempDir) throws IOException {

        Path file = tempDir.resolve("duplicate.txt");
        Files.writeString(file, "Original content");

        try (MongoConnection connection = new MongoConnection()) {

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                FileImportService service =
                        createFileImportService(connection, database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                ImportResult first = service.importPath(file);

                int originalChunkCount =
                        chunkRepository.findAll().size();

                ImportResult second = service.importPath(file);

                assertEquals(1, first.imported());
                assertEquals(0, first.updated());
                assertEquals(0, first.skipped());

                assertEquals(
                        originalChunkCount,
                        first.chunksCreated()
                );

                assertEquals(0, second.imported());
                assertEquals(0, second.updated());
                assertEquals(1, second.skipped());
                assertEquals(0, second.chunksCreated());

                assertEquals(
                        originalChunkCount,
                        chunkRepository.findAll().size()
                );

                assertEquals(
                        1,
                        database.getCollection("documents")
                                .countDocuments()
                );

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that modified files update their
     * documents and replace existing chunks.
     */
    @Test
    void shouldUpdateModifiedFile(@TempDir Path tempDir) throws IOException {

        Path file = tempDir.resolve("updated.txt");
        Files.writeString(file, "Original content");

        try (MongoConnection connection = new MongoConnection()) {

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                FileImportService service =
                        createFileImportService(connection, database);

                DocumentRepository repository =
                        new DocumentRepository(database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                ImportResult first = service.importPath(file);

                assertEquals(1, first.imported());

                String filePath =
                    file.toAbsolutePath().normalize().toString();

                DocumentModel original =
                        repository.findByFilePath(filePath);

                assertNotNull(original);

                String originalId = original.getId();
                String originalHash = original.getHash();

                Files.writeString(file, "Updated content");

                ImportResult second = service.importPath(file);

                assertEquals(0, second.imported());
                assertEquals(1, second.updated());
                assertEquals(0, second.skipped());
                assertEquals(0, second.failed());

                DocumentModel updated =
                        repository.findByFilePath(filePath);

                assertNotNull(updated);

                assertEquals(originalId, updated.getId());

                assertEquals(
                        "Updated content",
                        updated.getContent()
                );

                assertNotEquals(
                        originalHash,
                        updated.getHash()
                );

                List<Chunk> chunks =
                        chunkRepository.findByDocumentId(originalId);

                assertFalse(chunks.isEmpty());

                assertEquals(
                        chunks.size(),
                        second.chunksCreated()
                );

                assertTrue(chunks.stream().anyMatch(
                        chunk -> chunk.text()
                                .contains("Updated content")
                ));

                assertTrue(chunks.stream().noneMatch(
                        chunk -> chunk.text()
                                .contains("Original content")
                ));

                assertEquals(
                        1,
                        database.getCollection("documents")
                                .countDocuments()
                );

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that different files with identical
     * content are stored as separate documents.
     */
    @Test
    void shouldImportDifferentFilesWithSameContent(@TempDir Path tempDir) throws IOException {

        Path first = tempDir.resolve("first.txt");
        Path second = tempDir.resolve("second.txt");

        Files.writeString(first, "Same content");
        Files.writeString(second, "Same content");

        try (MongoConnection connection = new MongoConnection()) {

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                FileImportService service =
                        createFileImportService(connection, database);

                DocumentRepository repository =
                        new DocumentRepository(database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                ImportResult result =
                        service.importPath(tempDir);

                assertEquals(2, result.imported());
                assertEquals(0, result.updated());
                assertEquals(0, result.skipped());

                DocumentModel firstDocument =
                        repository.findByFilePath(
                                first.toAbsolutePath()
                                        .normalize().toString()
                        );

                DocumentModel secondDocument =
                        repository.findByFilePath(
                                second.toAbsolutePath()
                                        .normalize().toString()
                        );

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
                        database.getCollection("documents")
                                .countDocuments()
                );

                assertEquals(
                        chunkRepository.findAll().size(),
                        result.chunksCreated()
                );

                assertTrue(result.chunksCreated() > 0);

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that directory imports count
     * new and updated documents correctly.
     */
    @Test
    void shouldCountUpdatedFilesInDirectory(@TempDir Path tempDir) throws IOException {

        Path first = tempDir.resolve("first.txt");
        Path second = tempDir.resolve("second.md");

        Files.writeString(first, "Original content");

        try (MongoConnection connection = new MongoConnection()) {

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                FileImportService service =
                        createFileImportService(connection, database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                ImportResult firstImport =
                        service.importPath(first);

                assertEquals(1, firstImport.imported());

                Files.writeString(first, "Updated content");
                Files.writeString(second, "# New document");

                ImportResult result =
                        service.importDirectory(tempDir);

                assertEquals(1, result.imported());
                assertEquals(1, result.updated());
                assertEquals(0, result.skipped());
                assertEquals(0, result.failed());

                assertTrue(result.errors().isEmpty());

                assertEquals(
                        2,
                        database.getCollection("documents")
                                .countDocuments()
                );

                assertEquals(
                        chunkRepository.findAll().size(),
                        result.chunksCreated()
                );

                assertTrue(result.chunksCreated() > 0);

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that a failed import preserves the original
     * document and chunks without reporting created chunks.
     */
    @Test
    void shouldReportFailedImportAndPreserveExistingChunks(@TempDir Path tempDir) throws IOException {

        Path file = tempDir.resolve("rollback-test.txt");

        String originalContent =
                "Original MongoDB document content.";

        String updatedContent =
                "Updated Redis caching document content.";

        Files.writeString(file, originalContent);

        try (MongoConnection connection = new MongoConnection()) {

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                FileImportService service =
                        createFileImportService(connection, database);

                DocumentRepository documentRepository =
                        new DocumentRepository(database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                // Import the original document.
                ImportResult first = service.importPath(file);

                assertEquals(1, first.imported());
                assertEquals(0, first.failed());

                String filePath =
                        file.toAbsolutePath().normalize().toString();

                DocumentModel original =
                        documentRepository.findByFilePath(filePath);

                assertNotNull(original);

                String documentId = original.getId();
                String originalHash = original.getHash();

                List<Chunk> originalChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertFalse(originalChunks.isEmpty());

                // Reject replacement chunks with different text.
                database.runCommand(
                        new Document("collMod", "chunks")
                                .append(
                                        "validator",
                                        new Document(
                                                "text",
                                                new Document(
                                                        "$eq",
                                                        originalChunks.getFirst().text()
                                                )
                                        )
                                )
                                .append("validationLevel", "strict")
                                .append("validationAction", "error")
                );

                // Modify the file and attempt a new import.
                Files.writeString(file, updatedContent);

                ImportResult second = service.importPath(file);

                // Verify that the import reports failure.
                assertEquals(0, second.imported());
                assertEquals(0, second.updated());
                assertEquals(0, second.skipped());
                assertEquals(1, second.failed());
                assertEquals(0, second.chunksCreated());

                assertEquals(1, second.errors().size());

                // Verify that MongoDB document validation caused the failure.
                assertTrue(
                        second.errors().getFirst()
                                .contains("Failed to replace chunks for document"),
                        "Expected a chunk replacement failure"
                );

                // Verify that the original document was preserved.
                DocumentModel restored =
                        documentRepository.findById(documentId);

                assertNotNull(restored);

                assertEquals(
                        originalContent,
                        restored.getContent()
                );

                assertEquals(
                        originalHash,
                        restored.getHash()
                );

                // Verify that the original chunks were preserved.
                List<Chunk> restoredChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertEquals(originalChunks.size(), restoredChunks.size());

                for (int i = 0; i < originalChunks.size(); i++) {
                    Chunk originalChunk = originalChunks.get(i);
                    Chunk restoredChunk = restoredChunks.get(i);

                    assertEquals(originalChunk.documentId(), restoredChunk.documentId());
                    assertEquals(originalChunk.fileName(), restoredChunk.fileName());
                    assertEquals(originalChunk.chunkIndex(), restoredChunk.chunkIndex());
                    assertEquals(originalChunk.text(), restoredChunk.text());
                    assertEquals(originalChunk.embeddingModel(), restoredChunk.embeddingModel());

                    assertArrayEquals(originalChunk.embedding(), restoredChunk.embedding());
                }
                assertTrue(
                        restoredChunks.stream().noneMatch(
                                chunk -> chunk.text()
                                        .contains(updatedContent)
                        )
                );

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that an unchanged legacy document
     * receives missing chunks during reimport.
     */
    @Test
    void shouldGenerateChunksForLegacyDocumentWithoutChunks(@TempDir Path tempDir) throws IOException {

        Path file = tempDir.resolve("legacy.txt");

        String content =
                "Legacy document content without embeddings.";

        Files.writeString(file, content);

        try (MongoConnection connection = new MongoConnection()) {

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                DocumentRepository repository =
                        new DocumentRepository(database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                FileImportService service =
                        createFileImportService(connection, database);

                String filePath =
                        file.toAbsolutePath().normalize().toString();

                // Simulate a document imported before chunk integration.
                DocumentModel legacyDocument = new DocumentModel(
                        file.getFileName().toString(),
                        filePath,
                        content,
                        HashUtil.sha256(content),
                        Instant.now()
                );

                String documentId =
                        repository.save(legacyDocument);

                // Verify that the legacy document has no chunks.
                assertTrue(
                        chunkRepository.findByDocumentId(documentId)
                                .isEmpty()
                );

                // Reimport the unchanged file.
                ImportResult result =
                        service.importPath(file);

                // The missing chunks should be generated.
                assertEquals(0, result.imported());
                assertEquals(1, result.updated());
                assertEquals(0, result.skipped());
                assertEquals(0, result.failed());

                List<Chunk> chunks =
                        chunkRepository.findByDocumentId(documentId);

                assertFalse(chunks.isEmpty());

                assertEquals(
                        chunks.size(),
                        result.chunksCreated()
                );

                // The original document ID must remain unchanged.
                DocumentModel restored =
                        repository.findByFilePath(filePath);

                assertNotNull(restored);
                assertEquals(documentId, restored.getId());

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that reimporting a document repairs stale chunks
     * left by a previous document-only update.
     */
    @Test
    void shouldRebuildStaleChunksAfterDocumentOnlyUpdate(@TempDir Path tempDir) throws IOException {

        Path file = tempDir.resolve("stale-chunks.txt");

        String originalContent =
                "Original document about MongoDB transactions.";

        String updatedContent =
                "Updated document about Redis caching.";

        Files.writeString(file, originalContent);

        try (MongoConnection connection = new MongoConnection()) {

            MongoDatabase database =
                    createTestDatabase(connection);

            try {
                DocumentRepository repository =
                        new DocumentRepository(database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                FileImportService service =
                        createFileImportService(connection, database);

                // Import the original document and its chunks.
                ImportResult first = service.importPath(file);

                assertEquals(1, first.imported());
                assertEquals(0, first.failed());

                String filePath =
                        file.toAbsolutePath().normalize().toString();

                DocumentModel original =
                        repository.findByFilePath(filePath);

                assertNotNull(original);

                String documentId = original.getId();

                List<Chunk> originalChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertFalse(originalChunks.isEmpty());

                // Simulate a legacy document-only update.
                DocumentModel staleDocument =
                        repository.findById(documentId);

                staleDocument.setContent(updatedContent);
                staleDocument.setHash(
                        HashUtil.sha256(updatedContent)
                );

                // Update only the document, leaving old chunks intact.
                assertTrue(repository.update(staleDocument));

                // Verify that the legacy update left chunk metadata outdated.
                DocumentModel beforeRepair =
                        repository.findById(documentId);

                assertNotNull(beforeRepair);

                assertNotEquals(
                        beforeRepair.getHash(),
                        beforeRepair.getChunksContentHash()
                );

                // Update the source file to match the document hash.
                Files.writeString(file, updatedContent);

                // Reimport the unchanged document.
                ImportResult result = service.importPath(file);

                assertEquals(0, result.imported());
                assertEquals(1, result.updated());
                assertEquals(0, result.skipped());
                assertEquals(0, result.failed());

                DocumentModel repaired =
                        repository.findById(documentId);

                assertNotNull(repaired);

                // Verify chunk metadata now matches the document.
                assertEquals(
                        repaired.getHash(),
                        repaired.getChunksContentHash()
                );

                List<Chunk> repairedChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertFalse(repairedChunks.isEmpty());

                assertEquals(
                        repairedChunks.size(),
                        result.chunksCreated()
                );

                // Verify old chunks were replaced.
                assertTrue(repairedChunks.stream().noneMatch(
                        chunk -> chunk.text().contains(originalContent)
                ));

                assertTrue(repairedChunks.stream().anyMatch(
                        chunk -> chunk.text().contains(updatedContent)
                ));

            } finally {
                database.drop();
            }
        }
    }

}
