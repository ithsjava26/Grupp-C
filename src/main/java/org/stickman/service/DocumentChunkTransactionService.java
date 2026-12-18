package org.stickman.service;

import com.mongodb.client.ClientSession;
import org.bson.types.ObjectId;
import org.stickman.chunking.ChunkRepository;
import org.stickman.documents.DocumentModel;
import org.stickman.documents.DocumentRepository;
import org.stickman.embedding.ChunkEmbeddingService;
import org.stickman.model.Chunk;
import org.stickman.mongos.MongoConnection;

import java.util.List;
import java.util.Objects;

/**
 * Coordinates atomic storage of documents and chunks.
 * This class ties together MongoConnection, DocumentRepository +
 * ChunkRepository and ChunkEmbeddingService.
 */
public class DocumentChunkTransactionService {

    private final MongoConnection connection;
    private final DocumentRepository documentRepository;
    private final ChunkRepository chunkRepository;
    private final ChunkEmbeddingService chunkEmbeddingService;

    public DocumentChunkTransactionService(
            MongoConnection connection,
            DocumentRepository documentRepository,
            ChunkRepository chunkRepository,
            ChunkEmbeddingService chunkEmbeddingService) {

        this.connection = Objects.requireNonNull(connection);
        this.documentRepository = Objects.requireNonNull(documentRepository);
        this.chunkRepository = Objects.requireNonNull(chunkRepository);
        this.chunkEmbeddingService = Objects.requireNonNull(chunkEmbeddingService);
    }

    /**
     * Generates embeddings and atomically saves a new document
     * together with its chunks.
     *
     * @param document document to import
     * @return ID of the saved document
     */
    public String saveNewDocument(DocumentModel document) {

        Objects.requireNonNull(
                document,
                "Document cannot be null"
        );

        // Generate the document ID before starting the transaction.
        ObjectId objectId = new ObjectId();
        String documentId = objectId.toHexString();

        // Generate all embeddings before starting the transaction.
        List<Chunk> chunks =
                chunkEmbeddingService.generateChunkEmbeddings(
                        documentId,
                        document.getFileName(),
                        document.getContent()
                );

        try (ClientSession session =
                     connection.getClient().startSession()) {

            session.startTransaction();

            try {
                documentRepository.save(
                        session,
                        document,
                        objectId
                );

                chunkRepository.saveAll(
                        session,
                        chunks
                );

                session.commitTransaction();

                return documentId;

            } catch (RuntimeException e) {

                if (session.hasActiveTransaction()) {
                    try {
                        session.abortTransaction();
                    } catch (RuntimeException abortException) {
                        e.addSuppressed(abortException);
                    }
                }

                throw e;
            }
        }
    }

}
