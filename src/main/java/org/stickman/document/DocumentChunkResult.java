package org.stickman.document;

/**
 * Represents the result of a successful document
 * and chunk transaction.
 *
 * @param documentId ID of the stored document
 * @param chunksCreated number of stored chunks
 */
public record DocumentChunkResult(String documentId, int chunksCreated) {}
