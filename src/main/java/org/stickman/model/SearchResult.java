package org.stickman.model;

public record SearchResult(
        String documentId,
        String fileName,
        String text,
        double score,
        Integer chunkIndex
) {}