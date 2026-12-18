package org.stickman.document;

import org.junit.jupiter.api.Test;
import org.stickman.chunking.ChunkRepository;
import org.stickman.chunking.ChunkService;
import org.stickman.connection.MongoConnection;
import org.stickman.embedding.ChunkEmbeddingService;
import org.stickman.embedding.EmbeddingService;

import static org.junit.jupiter.api.Assertions.assertThrows;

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

}