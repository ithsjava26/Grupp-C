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
     * Saves a new document and its chunks atomically.
     *
     * @param document document to import
     * @return ID of the saved document
     */
    public String saveNewDocument(DocumentModel document) {
        return saveNewDocumentWithResult(document).documentId();
    }

    /**
     * Atomically saves a document and its embedded chunks.
     *
     * @param document document to import
     * @return document ID and number of stored chunks
     */
    public DocumentChunkResult saveNewDocumentWithResult(DocumentModel document) {

        Objects.requireNonNull(
                document,
                "Document cannot be null"
        );

        // Generate the document ID before starting the transaction.
        ObjectId objectId = new ObjectId();
        String documentId = objectId.toHexString();

        // Generate embeddings before starting the transaction.
        List<Chunk> chunks =
                chunkEmbeddingService.generateChunkEmbeddings(
                        documentId,
                        document.getFileName(),
                        document.getContent()
                );

        // Prevent saving a document without generated chunks.
        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalStateException(
                    "No chunks were generated for document: " + documentId
            );
        }

        // Associate the stored chunks with the document content hash.
        document.setChunksContentHash(document.getHash());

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

                // Report chunks only after a successful commit.
                return new DocumentChunkResult(
                        documentId,
                        chunks.size()
                );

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
     */
    public void updateExistingDocument(DocumentModel document) {
        updateExistingDocumentWithResult(document);
    }

    /**
     * Atomically updates a document and replaces its chunks.
     *
     * @param document document containing updated content
     * @return document ID and number of stored replacement chunks
     */
    public DocumentChunkResult updateExistingDocumentWithResult(DocumentModel document) {

        Objects.requireNonNull(document, "Document cannot be null");

        String documentId = document.getId();

        if (documentId == null || !ObjectId.isValid(documentId)) {
            throw new IllegalArgumentException("Invalid document ID");
        }

        // Use the canonical document ID for chunk operations.
        documentId = new ObjectId(documentId).toHexString();

        // Generate embeddings before starting the transaction.
        List<Chunk> chunks =
                chunkEmbeddingService.generateChunkEmbeddings(
                        documentId,
                        document.getFileName(),
                        document.getContent()
                );

        // Prevent saving a document without generated chunks.
        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalStateException(
                    "No chunks were generated for document: " + documentId
            );
        }

        // Associate replacement chunks with the updated content hash.
        document.setChunksContentHash(document.getHash());

        try (ClientSession session =
                     connection.getClient().startSession()) {

            session.startTransaction();

            try {
                boolean updated =
                        documentRepository.update(session, document);

                if (!updated) {
                    throw new IllegalStateException(
                            "Document not found: " + documentId
                    );
                }

                chunkRepository.replaceByDocumentId(
                        session,
                        documentId,
                        chunks
                );

                session.commitTransaction();

                return new DocumentChunkResult(
                        documentId,
                        chunks.size()
                );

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
