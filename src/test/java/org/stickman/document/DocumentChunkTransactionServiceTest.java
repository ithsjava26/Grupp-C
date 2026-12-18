package org.stickman.document;

import com.mongodb.client.model.Filters;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.stickman.chunking.ChunkRepository;
import org.stickman.chunking.ChunkService;
import org.stickman.connection.MongoConnection;
import org.stickman.embedding.ChunkEmbeddingService;
import org.stickman.embedding.EmbeddingService;
import org.stickman.model.Chunk;
import org.stickman.util.HashUtil;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests document and chunk transaction coordination,
 * including input validation and atomic database operations.
 */
class DocumentChunkTransactionServiceTest {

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
                                chunk -> !chunk.embedding().isEmpty()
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
                                                        originalChunks.get(0).text()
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

                // The chunk insertion should fail.
                assertThrows(
                        IllegalStateException.class,
                        () -> service.updateExistingDocument(updatedDocument)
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
                        originalChunks.get(0).text(),
                        restoredChunks.get(0).text()
                );

            } finally {
                database.drop();
            }
        }
    }

}