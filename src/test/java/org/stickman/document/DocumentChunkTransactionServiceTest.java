package org.stickman.document;

import org.junit.jupiter.api.Test;
import org.stickman.chunking.ChunkRepository;
import org.stickman.chunking.ChunkService;
import org.stickman.connection.MongoConnection;
import org.stickman.embedding.ChunkEmbeddingService;
import org.stickman.embedding.EmbeddingService;

import static org.junit.jupiter.api.Assertions.assertThrows;

class DocumentChunkTransactionServiceTest {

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

}