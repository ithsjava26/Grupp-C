package org.stickman.document;

import com.mongodb.client.ClientSession;
import org.bson.types.ObjectId;
import org.stickman.chunking.ChunkRepository;
import org.stickman.embedding.ChunkEmbeddingService;
import org.stickman.model.Chunk;
import org.stickman.connection.MongoConnection;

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

    /**
     * Atomically updates an existing document and its chunks.
     *
     * @param document document containing updated content
     * @throws IllegalArgumentException if the document ID is invalid
     * @throws IllegalStateException if the document cannot be updated
     */
    public void updateExistingDocument(DocumentModel document) {

        Objects.requireNonNull(
                document,
                "Document cannot be null"
        );

        String documentId = document.getId();

        if (documentId == null ||
                !ObjectId.isValid(documentId)) {
            throw new IllegalArgumentException(
                    "Invalid document ID"
            );
        }

        // Normalize the document ID to lowercase hexadecimal.
        documentId = new ObjectId(documentId).toHexString();

        // Generate embeddings before starting the transaction.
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
                // Update the original document.
                boolean updated =
                        documentRepository.update(
                                session,
                                document
                        );

                if (!updated) {
                    throw new IllegalStateException(
                            "Document not found: " + documentId
                    );
                }

                // Replace chunks within the same transaction.
                chunkRepository.replaceByDocumentId(
                        session,
                        documentId,
                        chunks
                );

                session.commitTransaction();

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
