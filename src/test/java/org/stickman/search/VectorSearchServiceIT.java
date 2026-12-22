package org.stickman.search;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.stickman.chunking.ChunkRepository;
import org.stickman.chunking.ChunkService;
import org.stickman.embedding.ChunkEmbeddingService;
import org.stickman.embedding.EmbeddingService;
import org.stickman.model.Chunk;
import org.stickman.model.SearchResult;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the complete semantic search pipeline using real embeddings
 * and chunks stored in MongoDB.
 * Requires MongoDB, Ollama and the configured embedding model to be running.
 */
class VectorSearchServiceIT {

    private static VectorSearchService vectorSearchService;
    private static MongoClient mongoClient;
    private static MongoDatabase testDatabase;

    // Generate and store embedded test documents once for all tests
    @BeforeAll
    static void setUp() {
        EmbeddingService embeddingService = new EmbeddingService();
        ChunkService chunkService = new ChunkService();

        ChunkEmbeddingService chunkEmbeddingService =
                new ChunkEmbeddingService(chunkService, embeddingService);

        // Create an isolated MongoDB test database
        mongoClient = MongoClients.create("mongodb://localhost:27017");

        testDatabase = mongoClient.getDatabase(
                "stickman_vector_test_" + UUID.randomUUID()
        );

        ChunkRepository chunkRepository =
                new ChunkRepository(testDatabase);

        vectorSearchService = new VectorSearchService(
                embeddingService, chunkRepository
        );

        List<Chunk> chunks = new ArrayList<>();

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

        // Persist embedded chunks in MongoDB
        chunkRepository.saveAll(chunks);
    }

    // Remove the isolated test database and close the connection
    @AfterAll
    static void tearDown() {
        try {
            if (testDatabase != null) {
                testDatabase.drop();
            }
        } finally {
            if (mongoClient != null) {
                mongoClient.close();
            }
        }
    }

    // Verify that semantic search retrieves the relevant document
    @Test
    void retrievesRelevantDocument() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "Escaping from jail"
        );

        assertFalse(results.isEmpty());
        assertEquals("prison.txt", results.getFirst().fileName());
    }

    // Verify retrieval using different words with similar meaning
    @Test
    void retrievesDocumentUsingParaphrasedQuery() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "Preparing a sweet dessert in the kitchen"
        );

        assertEquals("cooking.txt", results.getFirst().fileName());
    }

    // Verify semantic search using a Swedish query
    @Test
    void supportsSwedishQueries() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "En person som gömmer sig från polisen"
        );

        assertEquals("swedish.txt", results.getFirst().fileName());
    }

    // Verify retrieval across different languages
    @Test
    void supportsCrossLanguageSearch() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "A planet with rings made of frozen water"
        );

        assertEquals("space.txt", results.getFirst().fileName());

        List<SearchResult> swedishResults = vectorSearchService.vectorSearch(
                "En planet med ringar av is"
        );

        assertEquals("space.txt", swedishResults.getFirst().fileName());
    }

    // Verify that real search results are ranked in descending order
    @Test
    void ranksRealEmbeddingsByDescendingScore() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "Java classes and objects"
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
                "Stickman's adventures"
        );

        assertTrue(results.size() <= 5);
    }

    // Verify that returned similarity scores are finite
    // and meet the minimum similarity threshold
    @Test
    void returnsValidSimilarityScores() {
        List<SearchResult> results = vectorSearchService.vectorSearch(
                "Growing vegetables"
        );

        assertFalse(results.isEmpty());

        for (SearchResult result : results) {
            assertTrue(Double.isFinite(result.score()));
            assertTrue(result.score() >= 0.28);
            assertTrue(result.score() <= 1.000001);
        }
    }

    // Verify that real search results respect the similarity threshold
// across queries with varying semantic relevance
    @Test
    void respectsSimilarityThresholdAcrossQueries() {
        List<String> queries = List.of(
                "Escaping from jail",
                "How to repair a dishwasher",
                "Best exercises for building leg muscles",
                "How to change a flat tyre",
                "Hur stickar man en halsduk?"
        );

        for (String query : queries) {
            List<SearchResult> results =
                    vectorSearchService.vectorSearch(query);

            assertTrue(results.size() <= 5);

            for (SearchResult result : results) {
                assertTrue(
                        result.score() >= 0.28,
                        "Result below similarity threshold for query: " + query
                );
            }
        }
    }
}