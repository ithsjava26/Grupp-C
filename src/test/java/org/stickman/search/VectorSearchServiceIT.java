package org.stickman.search;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.stickman.chunking.ChunkService;
import org.stickman.embedding.ChunkEmbeddingService;
import org.stickman.embedding.EmbeddingService;
import org.stickman.model.Chunk;
import org.stickman.model.SearchResult;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the complete semantic search pipeline using real embeddings.
 * Requires Ollama and the configured embedding model to be running.
 */
class VectorSearchServiceIT {

    private static VectorSearchService vectorSearchService;
    private static List<Chunk> chunks;

    // Generate embedded test documents once for all tests
    @BeforeAll
    static void setUp() {
        EmbeddingService embeddingService = new EmbeddingService();
        ChunkService chunkService = new ChunkService();

        ChunkEmbeddingService chunkEmbeddingService =
                new ChunkEmbeddingService(chunkService, embeddingService);

        vectorSearchService = new VectorSearchService(embeddingService);

        chunks = new ArrayList<>();

        chunks.addAll(chunkEmbeddingService.generateChunkEmbeddings(
                "doc1",
                "prison.txt",
                "The stickman escaped from prison by digging a tunnel "
                        + "underneath the prison walls."
        ));

        chunks.addAll(chunkEmbeddingService.generateChunkEmbeddings(
                "doc2",
                "cooking.txt",
                "To bake a chocolate cake, mix flour, sugar, cocoa powder, "
                        + "eggs and butter before placing it in the oven."
        ));

        chunks.addAll(chunkEmbeddingService.generateChunkEmbeddings(
                "doc3",
                "space.txt",
                "Saturn is a gas giant surrounded by rings made "
                        + "primarily of ice and rock."
        ));

        chunks.addAll(chunkEmbeddingService.generateChunkEmbeddings(
                "doc4",
                "programming.txt",
                "Object-oriented programming organizes software around "
                        + "classes, objects, encapsulation and inheritance."
        ));

        chunks.addAll(chunkEmbeddingService.generateChunkEmbeddings(
                "doc5",
                "swedish.txt",
                "Streckgubben gömde sig i skogen för att undvika "
                        + "att bli upptäckt av polisen."
        ));

        chunks.addAll(chunkEmbeddingService.generateChunkEmbeddings(
                "doc6",
                "gardening.txt",
                "Tomato plants require sunlight, regular watering "
                        + "and nutrient-rich soil to grow."
        ));
    }

    // Verify that semantic search retrieves the relevant document
    @Test
    void retrievesRelevantDocument() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "Escaping from jail", chunks
        );

        assertFalse(results.isEmpty());
        assertEquals("prison.txt", results.getFirst().fileName());
    }

    // Verify retrieval using different words with similar meaning
    @Test
    void retrievesDocumentUsingParaphrasedQuery() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "Preparing a sweet dessert in the kitchen", chunks
        );

        assertEquals("cooking.txt", results.getFirst().fileName());
    }

    // Verify semantic search using a Swedish query
    @Test
    void supportsSwedishQueries() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "En person som gömmer sig från polisen", chunks
        );

        assertEquals("swedish.txt", results.getFirst().fileName());
    }

    // Verify retrieval across different languages
    @Test
    void supportsCrossLanguageSearch() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "A planet with rings made of frozen water", chunks
        );

        assertEquals("space.txt", results.getFirst().fileName());

        List<SearchResult> swedishResults = vectorSearchService.vectorSearch(
                "En planet med ringar av is", chunks
        );

        assertEquals("space.txt", swedishResults.getFirst().fileName());
    }

    // Verify that real search results are ranked in descending order
    @Test
    void ranksRealEmbeddingsByDescendingScore() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "Java classes and objects", chunks
        );

        assertEquals("programming.txt", results.getFirst().fileName());

        for (int i = 1; i < results.size(); i++) {
            assertTrue(
                    results.get(i - 1).score() >= results.get(i).score()
            );
        }
    }

    // Verify that the result limit is applied to real embeddings
    @Test
    void returnsMaximumFiveResults() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "Stickman's adventures", chunks
        );

        assertEquals(5, results.size());
    }

    // Verify that all returned similarity scores are finite and valid
    @Test
    void returnsValidSimilarityScores() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "Growing vegetables", chunks
        );

        assertFalse(results.isEmpty());

        for (SearchResult result : results) {
            assertTrue(Double.isFinite(result.score()));
            assertTrue(result.score() >= -1.000001);
            assertTrue(result.score() <= 1.000001);
        }
    }
}