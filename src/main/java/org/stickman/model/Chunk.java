package org.stickman.model;

import java.util.List;

/**
 * Represents a document chunk with its source metadata,
 * text content and embedding vector.
 */
public record Chunk(
        String documentId,
        String fileName,
        int chunkIndex,
        String text,
        List<Double> embedding,
        String embeddingModel
) {}