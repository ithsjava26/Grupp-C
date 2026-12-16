package org.stickman.search;

import org.stickman.embedding.EmbeddingService;
import org.stickman.model.Chunk;
import org.stickman.model.SearchResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Performs semantic vector search by comparing query embeddings
 * with document chunk embeddings using cosine similarity.
 */
public class VectorSearchService {

    private static final int MAX_RESULTS = 5;
    private final EmbeddingService embeddingService;

    public VectorSearchService(EmbeddingService embeddingService) {
        this.embeddingService = Objects.requireNonNull(
                embeddingService, "EmbeddingService cannot be null."
        );
    }

    public List<SearchResult> vectorSearch(String query, List<Chunk> chunks) {
        List<SearchResult> results = new ArrayList<>();

        // Validate search query
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Query cannot be null or blank.");
        }

        // Validate chunk collection
        if (chunks == null) {
            throw new IllegalArgumentException("Chunks cannot be null.");
        }

        // Return no results if there are no chunks to search
        if (chunks.isEmpty()) {
                return List.of();
        }

        // Generate embedding for the search query
        List<Double> queryEmbedding = embeddingService.generateEmbedding(query);
        for (Chunk chunk : chunks) {

            // Skip chunks with missing embeddings
            if (chunk == null || chunk.embedding() == null) {
                continue;
            }
            // Skip chunks generated with a different embedding model
            if (!embeddingService.getModel().equals(chunk.embeddingModel())) {
                continue;
            }

            // Skip chunks with incompatible vector dimensions
            if (chunk.embedding().size() != queryEmbedding.size()) {
                continue;
            }

            try {
                // Calculate semantic similarity
                double score = CosineSimilarity.calculate(queryEmbedding, chunk.embedding());

                // Construct search result with source metadata and similarity score
                SearchResult result = new SearchResult(
                        chunk.documentId(),
                        chunk.fileName(),
                        chunk.text(),
                        score,
                        chunk.chunkIndex()
                );

                results.add(result);

            } catch (IllegalArgumentException e) {
                // Skip chunks containing invalid embedding vectors
            }
        }
        // Rank results by descending similarity score, so most relevant search results come first
        results.sort(Comparator.comparingDouble(SearchResult::score).reversed());
        // Return the highest-ranking results
        return results.stream()         //	Creates a stream from results list.
                .limit(MAX_RESULTS)     // Keeps at most 5 results
                .toList();              // Collects them into an unmodifiable list
    }
}