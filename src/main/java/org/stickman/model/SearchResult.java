package org.stickman.model;

/**
 * Represents a search result shared by full-text and vector searches.
 *
 * @param documentId the unique identifier of the source document
 * @param fileName the name of the source file
 * @param text the matching text excerpt or chunk
 * @param score the relevance or similarity score of the search result
 * @param chunkIndex the zero-based chunk index, or null for full-text results
 */
public record SearchResult(
        String documentId,
        String fileName,
        String text,
        double score,
        Integer chunkIndex
) {}