package org.stickman.document;

import com.mongodb.client.MongoDatabase;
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