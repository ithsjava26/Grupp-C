package org.stickman.search;

import org.stickman.embedding.EmbeddingService;
import org.stickman.model.Chunk;
import org.stickman.model.SearchResult;
import org.stickman.chunking.ChunkRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Performs semantic vector search by comparing query embeddings
 * with document chunk embeddings using cosine similarity.
 * Filters results below a minimum similarity threshold and
 * returns up to five highest-ranking results.
 */
public class VectorSearchService {

    private static final int MAX_RESULTS = 5;
    private static final double MIN_SIMILARITY_SCORE = 0.28;
    private final EmbeddingService embeddingService;
    private final Supplier<List<Chunk>> chunkSupplier;

    public VectorSearchService(EmbeddingService embeddingService,
                               ChunkRepository chunkRepository) {

        this(embeddingService, Objects.requireNonNull(
                chunkRepository, "ChunkRepository cannot be null."
        )::findAll);
    }

    // Allows isolated testing without a database connection
    VectorSearchService(EmbeddingService embeddingService,
                        Supplier<List<Chunk>> chunkSupplier) {

        this.embeddingService = Objects.requireNonNull(
                embeddingService, "EmbeddingService cannot be null."
        );

        this.chunkSupplier = Objects.requireNonNull(
                chunkSupplier, "Chunk supplier cannot be null."
        );
    }

    /**
     * Performs semantic search across all stored document chunks.
     */
    public List<SearchResult> vectorSearch(String query) {

        // Validate the query before accessing MongoDB
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "Query cannot be null or blank."
            );
        }

        // Retrieve stored chunks from MongoDB
        List<Chunk> chunks = chunkSupplier.get();

        // Delegate similarity calculation and ranking
        return vectorSearch(query, chunks);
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
        float[] queryEmbedding = embeddingService.generateEmbedding(query);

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
            if (chunk.embedding().length != queryEmbedding.length) {
                continue;
            }

            try {
                // Calculate semantic similarity
                double score = CosineSimilarity.calculate(
                        queryEmbedding, chunk.embedding());

                // Skip results below the minimum similarity threshold
                if (score < MIN_SIMILARITY_SCORE) {
                    continue;
                }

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

        // Rank results by descending similarity score
        results.sort(Comparator.comparingDouble(SearchResult::score).reversed());

        // Return the highest-ranking results
        return results.stream()
                .limit(MAX_RESULTS)
                .toList();
    }
}