package org.stickman.chunking;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.ClientSession;
import org.bson.Document;
import org.stickman.model.Chunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Handles MongoDB storage and retrieval of document chunks
 * and their embedding vectors.
 */
public class ChunkRepository {

    private final MongoCollection<Document> collection;

    public ChunkRepository(MongoDatabase database) {

        Objects.requireNonNull(database, "Database cannot be null");

        this.collection = database.getCollection("chunks");

        collection.createIndex(Indexes.ascending("documentId"));
    }

    /**
     * Saves a list of chunks in MongoDB.
     *
     * @param chunks chunks to save
     */
    public void saveAll(List<Chunk> chunks) {

        Objects.requireNonNull(chunks, "Chunks cannot be null");

        if (chunks.isEmpty()) {
            return;
        }

        List<Document> documents = new ArrayList<>();

        for (Chunk chunk : chunks) {
            documents.add(toMongoDocument(chunk));
        }

        try {
            collection.insertMany(documents);

        } catch (MongoException e) {
            throw new IllegalStateException(
                    "Failed to save chunks in MongoDB", e
            );
        }
    }

    /**
     * Saves chunks within an existing MongoDB session.
     *
     * @param session active MongoDB session
     * @param chunks chunks to save
     */
    public void saveAll(ClientSession session, List<Chunk> chunks) {

        if (session == null) {
            throw new IllegalArgumentException(
                    "Session cannot be null"
            );
        }

        Objects.requireNonNull(
                chunks,
                "Chunks cannot be null"
        );

        if (chunks.isEmpty()) {
            return;
        }

        List<Document> documents = new ArrayList<>();

        for (Chunk chunk : chunks) {
            documents.add(toMongoDocument(chunk));
        }

        try {
            collection.insertMany(session, documents);
        } catch (MongoException e) {
            throw new IllegalStateException(
                    "Failed to save chunks in MongoDB", e
            );
        }
    }

    /**
     * Retrieves all stored chunks.
     *
     * @return list of stored chunks
     */
    public List<Chunk> findAll() {

        try {
            List<Chunk> chunks = new ArrayList<>();

            for (Document document : collection.find()) {
                chunks.add(mapChunk(document));
            }

            return chunks;

        } catch (MongoException e) {
            throw new IllegalStateException(
                    "Failed to retrieve chunks from MongoDB", e
            );
        }
    }

    /**
     * Retrieves chunks belonging to a specific document.
     *
     * @param documentId ID of the original document
     * @return list of matching chunks
     */
    public List<Chunk> findByDocumentId(String documentId) {

        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document ID cannot be empty"
            );
        }

        try {
            List<Chunk> chunks = new ArrayList<>();

            for (Document document : collection.find(
                    Filters.eq("documentId", documentId)
            ).sort(new Document("chunkIndex", 1))) {

                chunks.add(mapChunk(document));
            }

            return chunks;

        } catch (MongoException e) {
            throw new IllegalStateException(
                    "Failed to retrieve chunks for document: "
                            + documentId, e
            );
        }
    }

    /**
     * Converts a Chunk into a MongoDB document.
     */
    private Document toMongoDocument(Chunk chunk) {

        Objects.requireNonNull(chunk, "Chunk cannot be null");

        return new Document()
                .append("documentId", chunk.documentId())
                .append("fileName", chunk.fileName())
                .append("chunkIndex", chunk.chunkIndex())
                .append("text", chunk.text())
                .append("embedding", chunk.embedding())
                .append("embeddingModel", chunk.embeddingModel());
    }

    /**
     * Converts a MongoDB document into a Chunk.
     */
    private Chunk mapChunk(Document document) {

        return new Chunk(
                document.getString("documentId"),
                document.getString("fileName"),
                document.getInteger("chunkIndex"),
                document.getString("text"),
                document.getList("embedding", Double.class),
                document.getString("embeddingModel")
        );
    }

    /**
     * Replaces all chunks belonging to a specific document.
     * @Deprecated Since MongoDB operations are not thread-safe, this method should not be used.
     * Instead, use replaceByDocumentId(ClientSession session, String documentId, List<Chunk> newChunks).
     *
     * @param documentId ID of the original document
     * @param newChunks replacement chunks
     * @throws IllegalArgumentException if the input is invalid
     * @throws IllegalStateException if MongoDB operations fail
     */
    @Deprecated(since="Implementation of ClientSession")
    public void replaceByDocumentId(String documentId, List<Chunk> newChunks) {

        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document ID cannot be empty"
            );
        }

        Objects.requireNonNull(
                newChunks,
                "New chunks cannot be null"
        );

        // Validate all chunks before modifying MongoDB.
        for (Chunk chunk : newChunks) {

            if (chunk == null) {
                throw new IllegalArgumentException(
                        "Chunk cannot be null"
                );
            }

            if (!documentId.equals(chunk.documentId())) {
                throw new IllegalArgumentException(
                        "Chunk belongs to another document"
                );
            }
        }

        // Convert chunks before modifying the database.
        List<Document> documents = new ArrayList<>();

        for (Chunk chunk : newChunks) {
            documents.add(toMongoDocument(chunk));
        }

        try {
            // Remove existing chunks for this document.
            collection.deleteMany(
                    Filters.eq("documentId", documentId)
            );

            // Insert replacement chunks.
            if (!documents.isEmpty()) {
                collection.insertMany(documents);
            }

        } catch (MongoException e) {
            throw new IllegalStateException(
                    "Failed to replace chunks for document: "
                            + documentId, e
            );
        }
    }

    /**
     * Replaces document chunks within an existing MongoDB session.
     *
     * @param session active MongoDB session
     * @param documentId ID of the original document
     * @param newChunks replacement chunks
     */
    public void replaceByDocumentId(ClientSession session, String documentId, List<Chunk> newChunks) {

        if (session == null) {
            throw new IllegalArgumentException(
                    "Session cannot be null"
            );
        }

        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document ID cannot be empty"
            );
        }

        Objects.requireNonNull(
                newChunks,
                "New chunks cannot be null"
        );

        // Validate all chunks before modifying MongoDB.
        for (Chunk chunk : newChunks) {

            if (chunk == null) {
                throw new IllegalArgumentException(
                        "Chunk cannot be null"
                );
            }

            if (!documentId.equals(chunk.documentId())) {
                throw new IllegalArgumentException(
                        "Chunk belongs to another document"
                );
            }
        }

        // Convert chunks before modifying the database.
        List<Document> documents = new ArrayList<>();

        for (Chunk chunk : newChunks) {
            documents.add(toMongoDocument(chunk));
        }

        try {
            // Remove existing chunks within the session.
            collection.deleteMany(
                    session,
                    Filters.eq("documentId", documentId)
            );

            // Insert replacement chunks within the same session.
            if (!documents.isEmpty()) {
                collection.insertMany(session, documents);
            }

        } catch (MongoException e) {
            throw new IllegalStateException(
                    "Failed to replace chunks for document: "
                            + documentId, e
            );
        }
    }

}
