package org.stickman.document;

import com.mongodb.MongoException;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.MongoBulkWriteException;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.stickman.chunking.ChunkRepository;
import org.stickman.chunking.ChunkService;
import org.stickman.connection.MongoConnection;
import org.stickman.embedding.ChunkEmbeddingService;
import org.stickman.embedding.EmbeddingService;
import org.stickman.model.Chunk;
import org.stickman.util.HashUtil;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for transactional document and chunk
 * storage, updates, rollback and embedding generation.
 */
public class DocumentChunkTransactionServiceIT {

    /**
     * Verifies that a transaction saves a document
     * and its embedded chunks together.
     */
    @Test
    void shouldSaveDocumentAndChunksInTransaction() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository documentRepository =
                    new DocumentRepository(connection.getDatabase());

            ChunkRepository chunkRepository =
                    new ChunkRepository(connection.getDatabase());

            ChunkEmbeddingService chunkEmbeddingService =
                    new ChunkEmbeddingService(
                            new ChunkService(),
                            new EmbeddingService()
                    );

            DocumentChunkTransactionService service =
                    new DocumentChunkTransactionService(
                            connection,
                            documentRepository,
                            chunkRepository,
                            chunkEmbeddingService
                    );

            String uniquePath =
                    "transaction-test-" + UUID.randomUUID() + ".txt";

            DocumentModel document = new DocumentModel(
                    "transaction-test.txt",
                    uniquePath,
                    "This is a test document for MongoDB transactions.",
                    HashUtil.sha256(
                            "This is a test document for MongoDB transactions."
                    ),
                    Instant.now()
            );

            String documentId = null;

            try {
                documentId = service.saveNewDocument(document);

                DocumentModel savedDocument =
                        documentRepository.findById(documentId);

                assertNotNull(savedDocument);

                // Verify that chunk metadata matches the document content.
                assertEquals(
                        savedDocument.getHash(),
                        savedDocument.getChunksContentHash()
                );

                List<Chunk> savedChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertFalse(savedChunks.isEmpty());

                assertEquals(
                        savedChunks.size(),
                        savedChunks.stream()
                                .filter(chunk ->
                                        savedDocument.getId().equals(
                                                chunk.documentId()
                                        )
                                )
                                .count()
                );

                assertTrue(
                        savedChunks.stream().allMatch(
                                chunk -> chunk.embedding() != null
                                        && chunk.embedding().length > 0
                        )
                );

            } finally {

                if (documentId != null) {
                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq(
                                            "_id",
                                            new ObjectId(documentId)
                                    )
                            );

                    connection.getDatabase()
                            .getCollection("chunks")
                            .deleteMany(
                                    Filters.eq(
                                            "documentId",
                                            documentId
                                    )
                            );
                }
            }
        }
    }

    /**
     * Verifies that updating a document atomically
     * replaces its content and embedded chunks.
     */
    @Test
    void shouldUpdateDocumentAndReplaceChunksInTransaction() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository documentRepository =
                    new DocumentRepository(connection.getDatabase());

            ChunkRepository chunkRepository =
                    new ChunkRepository(connection.getDatabase());

            ChunkEmbeddingService embeddingService =
                    new ChunkEmbeddingService(
                            new ChunkService(),
                            new EmbeddingService()
                    );

            DocumentChunkTransactionService service =
                    new DocumentChunkTransactionService(
                            connection,
                            documentRepository,
                            chunkRepository,
                            embeddingService
                    );

            String originalContent =
                    "The original document describes MongoDB.";

            String updatedContent =
                    "The updated document describes Redis caching.";

            DocumentModel document = new DocumentModel(
                    "update-test.txt",
                    "update-test-" + UUID.randomUUID() + ".txt",
                    originalContent,
                    HashUtil.sha256(originalContent),
                    Instant.now()
            );

            String documentId = null;

            try {
                // Save the original document and chunks.
                documentId = service.saveNewDocument(document);

                List<Chunk> originalChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertFalse(originalChunks.isEmpty());

                // Retrieve the saved document with its MongoDB ID.
                DocumentModel savedDocument =
                        documentRepository.findById(documentId);

                assertNotNull(savedDocument);

                // Modify the document.
                savedDocument.setContent(updatedContent);
                savedDocument.setHash(
                        HashUtil.sha256(updatedContent)
                );
                savedDocument.setLastModified(Instant.now());

                // Update the document and replace its chunks.
                service.updateExistingDocument(savedDocument);

                DocumentModel updatedDocument =
                        documentRepository.findById(documentId);

                assertNotNull(updatedDocument);
                assertEquals(documentId, updatedDocument.getId());
                assertEquals(
                        updatedContent,
                        updatedDocument.getContent()
                );

                // Verify that chunk metadata matches the updated document.
                assertEquals(
                        updatedDocument.getHash(),
                        updatedDocument.getChunksContentHash()
                );

                assertNotEquals(
                        HashUtil.sha256(originalContent),
                        updatedDocument.getChunksContentHash()
                );

                List<Chunk> updatedChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertFalse(updatedChunks.isEmpty());

                // Verify that the new chunks contain updated content.
                assertTrue(
                        updatedChunks.stream().anyMatch(
                                chunk -> chunk.text()
                                        .contains("Redis caching")
                        )
                );

                // Verify that old content is no longer stored.
                assertTrue(
                        updatedChunks.stream().noneMatch(
                                chunk -> chunk.text()
                                        .contains("original document")
                        )
                );

            } finally {

                if (documentId != null) {

                    connection.getDatabase()
                            .getCollection("chunks")
                            .deleteMany(
                                    Filters.eq(
                                            "documentId",
                                            documentId
                                    )
                            );

                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq(
                                            "_id",
                                            new ObjectId(documentId)
                                    )
                            );
                }
            }
        }
    }

    /**
     * Verifies that a failed chunk insertion rolls back
     * both document updates and chunk replacement.
     */
    @Test
    void shouldRollbackDocumentAndChunksOnFailure() {

        try (MongoConnection connection = new MongoConnection()) {

            String databaseName =
                    "rollback_test_" + UUID.randomUUID()
                            .toString().replace("-", "");

            MongoDatabase database =
                    connection.getClient().getDatabase(databaseName);

            try {
                DocumentRepository documentRepository =
                        new DocumentRepository(database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                ChunkEmbeddingService chunkEmbeddingService =
                        new ChunkEmbeddingService(
                                new ChunkService(),
                                new EmbeddingService()
                        );

                DocumentChunkTransactionService service =
                        new DocumentChunkTransactionService(
                                connection,
                                documentRepository,
                                chunkRepository,
                                chunkEmbeddingService
                        );

                String originalContent =
                        "Original content about MongoDB.";

                DocumentModel document = new DocumentModel(
                        "rollback-test.txt",
                        "rollback-test.txt",
                        originalContent,
                        HashUtil.sha256(originalContent),
                        Instant.now()
                );

                // Save the original document and chunks.
                String documentId =
                        service.saveNewDocument(document);

                List<Chunk> originalChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertFalse(originalChunks.isEmpty());

                // Reject new chunk insertions using collection validation.
                database.runCommand(
                        new Document("collMod", "chunks")
                                .append("validator",
                                        new Document("text",
                                                new Document("$eq",
                                                        originalChunks.getFirst().text()
                                                )
                                        )
                                )
                                .append("validationLevel", "strict")
                                .append("validationAction", "error")
                );

                // Modify the existing document.
                DocumentModel updatedDocument =
                        documentRepository.findById(documentId);

                String updatedContent =
                        "Updated content about Redis caching.";

                updatedDocument.setContent(updatedContent);
                updatedDocument.setHash(
                        HashUtil.sha256(updatedContent)
                );

                // Capture the exception from the failed transaction.
                IllegalStateException exception = assertThrows(
                        IllegalStateException.class,
                        () -> service.updateExistingDocument(updatedDocument)
                );

                // Verify that MongoDB caused the failure.
                assertInstanceOf(
                        MongoException.class,
                        exception.getCause()
                );

                // Verify that MongoDB rejected the replacement chunks.
                MongoBulkWriteException mongoException =
                        assertInstanceOf(
                                MongoBulkWriteException.class,
                                exception.getCause()
                        );

                // Verify the document validation error code.
                assertTrue(
                        mongoException.getWriteErrors().stream()
                                .anyMatch(error -> error.getCode() == 121),
                        "Expected MongoDB document validation error (code 121)"
                );

                // Verify that the original document was restored.
                Document restoredDocument =
                        database.getCollection("documents")
                                .find(
                                        Filters.eq(
                                                "_id",
                                                new ObjectId(documentId)
                                        )
                                )
                                .first();

                assertNotNull(restoredDocument);

                assertEquals(
                        originalContent,
                        restoredDocument.getString("content")
                );

                assertEquals(
                        HashUtil.sha256(originalContent),
                        restoredDocument.getString("hash")
                );

                // Verify that the original chunks still exist.
                List<Chunk> restoredChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertEquals(
                        originalChunks.size(),
                        restoredChunks.size()
                );

                assertEquals(
                        originalChunks.getFirst().text(),
                        restoredChunks.getFirst().text()
                );

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that uppercase document IDs are normalized
     * before updating documents and replacing chunks.
     */
    @Test
    void shouldNormalizeUppercaseDocumentIdWhenUpdating() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository documentRepository =
                    new DocumentRepository(connection.getDatabase());

            ChunkRepository chunkRepository =
                    new ChunkRepository(connection.getDatabase());

            ChunkEmbeddingService chunkEmbeddingService =
                    new ChunkEmbeddingService(
                            new ChunkService(),
                            new EmbeddingService()
                    );

            DocumentChunkTransactionService service =
                    new DocumentChunkTransactionService(
                            connection,
                            documentRepository,
                            chunkRepository,
                            chunkEmbeddingService
                    );

            String originalContent =
                    "Original MongoDB content.";

            String updatedContent =
                    "Updated Redis caching content.";

            DocumentModel document = new DocumentModel(
                    "uppercase-test.txt",
                    "uppercase-test-" + UUID.randomUUID() + ".txt",
                    originalContent,
                    HashUtil.sha256(originalContent),
                    Instant.now()
            );

            String documentId = null;

            try {
                // Save document and original chunks.
                documentId = service.saveNewDocument(document);
                final String canonicalId = documentId;

                List<Chunk> originalChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertFalse(originalChunks.isEmpty());

                // Retrieve the saved document.
                DocumentModel savedDocument =
                        documentRepository.findById(documentId);

                assertNotNull(savedDocument);

                // Simulate an uppercase document ID.
                savedDocument.setId(
                        documentId.toUpperCase(Locale.ROOT)
                );

                savedDocument.setContent(updatedContent);
                savedDocument.setHash(
                        HashUtil.sha256(updatedContent)
                );

                // Update using the uppercase ID.
                service.updateExistingDocument(savedDocument);

                // Verify the original document was updated.
                DocumentModel updatedDocument =
                        documentRepository.findById(documentId);

                assertNotNull(updatedDocument);

                assertEquals(
                        updatedContent,
                        updatedDocument.getContent()
                );

                // Verify chunks are stored under the canonical ID.
                List<Chunk> updatedChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertFalse(updatedChunks.isEmpty());

                assertTrue(
                        updatedChunks.stream().allMatch(
                                chunk -> canonicalId.equals(
                                        chunk.documentId()
                                )
                        )
                );

                // Verify old chunks were replaced.
                assertTrue(
                        updatedChunks.stream().noneMatch(
                                chunk -> chunk.text()
                                        .contains("Original MongoDB content")
                        )
                );

                assertTrue(
                        updatedChunks.stream().anyMatch(
                                chunk -> chunk.text()
                                        .contains("Updated Redis caching content")
                        )
                );

                // Verify no chunks were stored under uppercase ID.
                assertTrue(
                        chunkRepository.findByDocumentId(
                                documentId.toUpperCase(Locale.ROOT)
                        ).isEmpty()
                );

            } finally {

                if (documentId != null) {

                    // Clean up both ID representations.
                    connection.getDatabase()
                            .getCollection("chunks")
                            .deleteMany(
                                    Filters.in(
                                            "documentId",
                                            List.of(
                                                    documentId,
                                                    documentId.toUpperCase(Locale.ROOT)
                                            )
                                    )
                            );

                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq(
                                            "_id",
                                            new ObjectId(documentId)
                                    )
                            );
                }
            }
        }
    }

    /**
     * Verifies that a successful transaction returns
     * the correct document ID and stored chunk count.
     */
    @Test
    void shouldReturnDocumentIdAndChunkCount() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository documentRepository =
                    new DocumentRepository(connection.getDatabase());

            ChunkRepository chunkRepository =
                    new ChunkRepository(connection.getDatabase());

            ChunkEmbeddingService chunkEmbeddingService =
                    new ChunkEmbeddingService(
                            new ChunkService(),
                            new EmbeddingService()
                    );

            DocumentChunkTransactionService service =
                    new DocumentChunkTransactionService(
                            connection,
                            documentRepository,
                            chunkRepository,
                            chunkEmbeddingService
                    );

            String content =
                    "MongoDB stores documents and their embeddings.";

            DocumentModel document = new DocumentModel(
                    "chunk-count-test.txt",
                    "chunk-count-" + UUID.randomUUID() + ".txt",
                    content,
                    HashUtil.sha256(content),
                    Instant.now()
            );

            String documentId = null;

            try {
                DocumentChunkResult result =
                        service.saveNewDocumentWithResult(document);

                documentId = result.documentId();

                List<Chunk> savedChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertNotNull(
                        documentRepository.findById(documentId)
                );

                assertFalse(savedChunks.isEmpty());

                assertEquals(
                        savedChunks.size(),
                        result.chunksCreated()
                );

            } finally {
                if (documentId != null) {
                    connection.getDatabase()
                            .getCollection("chunks")
                            .deleteMany(
                                    Filters.eq("documentId", documentId)
                            );

                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq(
                                            "_id",
                                            new ObjectId(documentId)
                                    )
                            );
                }
            }
        }
    }

    /**
     * Verifies that updating a document returns
     * the correct ID and replacement chunk count.
     */
    @Test
    void shouldReturnChunkCountWhenUpdatingDocument() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository documentRepository =
                    new DocumentRepository(connection.getDatabase());

            ChunkRepository chunkRepository =
                    new ChunkRepository(connection.getDatabase());

            ChunkEmbeddingService chunkEmbeddingService =
                    new ChunkEmbeddingService(
                            new ChunkService(),
                            new EmbeddingService()
                    );

            DocumentChunkTransactionService service =
                    new DocumentChunkTransactionService(
                            connection,
                            documentRepository,
                            chunkRepository,
                            chunkEmbeddingService
                    );

            String originalContent = "Original MongoDB content.";
            String updatedContent = "Updated Redis caching content.";

            DocumentModel document = new DocumentModel(
                    "update-count-test.txt",
                    "update-count-" + UUID.randomUUID() + ".txt",
                    originalContent,
                    HashUtil.sha256(originalContent),
                    Instant.now()
            );

            String documentId = null;

            try {
                documentId = service.saveNewDocument(document);

                DocumentModel savedDocument =
                        documentRepository.findById(documentId);

                assertNotNull(savedDocument);

                savedDocument.setContent(updatedContent);
                savedDocument.setHash(
                        HashUtil.sha256(updatedContent)
                );

                DocumentChunkResult result =
                        service.updateExistingDocumentWithResult(
                                savedDocument
                        );

                List<Chunk> storedChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertEquals(documentId, result.documentId());
                assertFalse(storedChunks.isEmpty());
                assertEquals(
                        storedChunks.size(),
                        result.chunksCreated()
                );

                assertEquals(
                        updatedContent,
                        documentRepository.findById(documentId)
                                .getContent()
                );

            } finally {
                if (documentId != null) {
                    connection.getDatabase()
                            .getCollection("chunks")
                            .deleteMany(
                                    Filters.eq("documentId", documentId)
                            );

                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq(
                                            "_id",
                                            new ObjectId(documentId)
                                    )
                            );
                }
            }
        }
    }

    /**
     * Verifies that saving a null document is rejected.
     */
    @Test
    void shouldRejectNullDocument() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository documentRepository =
                    new DocumentRepository(connection.getDatabase());

            ChunkRepository chunkRepository =
                    new ChunkRepository(connection.getDatabase());

            ChunkEmbeddingService chunkEmbeddingService =
                    new ChunkEmbeddingService(
                            new ChunkService(),
                            new EmbeddingService()
                    );

            DocumentChunkTransactionService service =
                    new DocumentChunkTransactionService(
                            connection,
                            documentRepository,
                            chunkRepository,
                            chunkEmbeddingService
                    );

            assertThrows(
                    NullPointerException.class,
                    () -> service.saveNewDocument(null)
            );
        }
    }

    /**
     * Verifies that updating a null document is rejected.
     */
    @Test
    void shouldRejectNullDocumentWhenUpdating() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository documentRepository =
                    new DocumentRepository(connection.getDatabase());

            ChunkRepository chunkRepository =
                    new ChunkRepository(connection.getDatabase());

            ChunkEmbeddingService chunkEmbeddingService =
                    new ChunkEmbeddingService(
                            new ChunkService(),
                            new EmbeddingService()
                    );

            DocumentChunkTransactionService service =
                    new DocumentChunkTransactionService(
                            connection,
                            documentRepository,
                            chunkRepository,
                            chunkEmbeddingService
                    );

            assertThrows(
                    NullPointerException.class,
                    () -> service.updateExistingDocument(null)
            );
        }
    }

    /**
     * Verifies that saving a document is rejected
     * when chunk generation returns an empty list.
     */
    @Test
    void shouldRejectEmptyChunksWhenSavingNewDocument() {

        try (MongoConnection connection = new MongoConnection()) {

            String databaseName =
                    "empty_chunks_test_" +
                            UUID.randomUUID().toString().replace("-", "");

            MongoDatabase database =
                    connection.getClient().getDatabase(databaseName);

            try {
                DocumentRepository documentRepository =
                        new DocumentRepository(database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                // Simulate a chunking service that returns no chunks.
                ChunkService emptyChunkService = new ChunkService() {
                    @Override
                    public List<String> chunkText(String text) {
                        return List.of();
                    }
                };

                ChunkEmbeddingService chunkEmbeddingService =
                        new ChunkEmbeddingService(
                                emptyChunkService,
                                new EmbeddingService()
                        );

                DocumentChunkTransactionService service =
                        new DocumentChunkTransactionService(
                                connection,
                                documentRepository,
                                chunkRepository,
                                chunkEmbeddingService
                        );

                String content = "Valid document content";

                DocumentModel document = new DocumentModel(
                        "empty-chunks-test.txt",
                        "empty-chunks-" + UUID.randomUUID() + ".txt",
                        content,
                        HashUtil.sha256(content),
                        Instant.now()
                );

                // Verify that an empty chunk list is rejected.
                assertThrows(
                        IllegalStateException.class,
                        () -> service.saveNewDocumentWithResult(document)
                );

                // Verify that no document or chunks were stored.
                assertEquals(
                        0,
                        database.getCollection("documents").countDocuments()
                );

                assertEquals(
                        0,
                        database.getCollection("chunks").countDocuments()
                );

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that an empty replacement list does not
     * remove existing document content or chunks.
     */
    @Test
    void shouldPreserveExistingChunksWhenGenerationReturnsEmpty() {

        try (MongoConnection connection = new MongoConnection()) {

            String databaseName =
                    "empty_replacement_test_" +
                            UUID.randomUUID().toString().replace("-", "");

            MongoDatabase database =
                    connection.getClient().getDatabase(databaseName);

            try {
                DocumentRepository documentRepository =
                        new DocumentRepository(database);

                ChunkRepository chunkRepository =
                        new ChunkRepository(database);

                String originalContent = "Original document content";
                String updatedContent = "Updated document content";

                DocumentModel document = new DocumentModel(
                        "replacement-test.txt",
                        "replacement-" + UUID.randomUUID() + ".txt",
                        originalContent,
                        HashUtil.sha256(originalContent),
                        Instant.now()
                );

                // Save an existing document.
                String documentId =
                        documentRepository.save(document);

                Chunk originalChunk = new Chunk(
                        documentId,
                        "replacement-test.txt",
                        0,
                        originalContent,
                        new float[]{0.1f, 0.2f, 0.3f},
                        "embeddinggemma"
                );

                chunkRepository.saveAll(List.of(originalChunk));

                // Simulate chunk generation returning no chunks.
                ChunkService emptyChunkService = new ChunkService() {
                    @Override
                    public List<String> chunkText(String text) {
                        return List.of();
                    }
                };

                ChunkEmbeddingService chunkEmbeddingService =
                        new ChunkEmbeddingService(
                                emptyChunkService,
                                new EmbeddingService()
                        );

                DocumentChunkTransactionService service =
                        new DocumentChunkTransactionService(
                                connection,
                                documentRepository,
                                chunkRepository,
                                chunkEmbeddingService
                        );

                // Retrieve the saved document with its MongoDB ID.
                DocumentModel updatedDocument =
                        documentRepository.findById(documentId);

                assertNotNull(updatedDocument);

                updatedDocument.setContent(updatedContent);
                updatedDocument.setHash(
                        HashUtil.sha256(updatedContent)
                );

                // The update must be rejected.
                assertThrows(
                        IllegalStateException.class,
                        () -> service.updateExistingDocumentWithResult(
                                updatedDocument
                        )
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
                        HashUtil.sha256(originalContent),
                        restored.getHash()
                );

                // Verify that the original chunk was preserved.
                List<Chunk> restoredChunks =
                        chunkRepository.findByDocumentId(documentId);

                assertEquals(1, restoredChunks.size());

                Chunk restoredChunk = restoredChunks.getFirst();

                assertEquals(originalChunk.documentId(), restoredChunk.documentId());
                assertEquals(originalChunk.fileName(), restoredChunk.fileName());
                assertEquals(originalChunk.chunkIndex(), restoredChunk.chunkIndex());
                assertEquals(originalChunk.text(), restoredChunk.text());
                assertEquals(originalChunk.embeddingModel(), restoredChunk.embeddingModel());

                assertArrayEquals(
                        originalChunk.embedding(),
                        restoredChunk.embedding()
                );

            } finally {
                database.drop();
            }
        }
    }
}
