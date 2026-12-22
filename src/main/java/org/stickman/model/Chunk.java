package org.stickman.model;

/**
 * Represents a document chunk with its source metadata,
 * text content and embedding vector.
 */
public record Chunk(
        String documentId,
        String fileName,
        int chunkIndex,
        String text,
        float[] embedding,
        String embeddingModel
) {}