package org.stickman.search;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.stickman.embedding.EmbeddingService;
import org.stickman.model.Chunk;
import org.stickman.model.SearchResult;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests vector search functionality, ranking, result limits,
 * input validation and embedding compatibility.
 */
class VectorSearchServiceTest {

    private static final double DELTA = 0.000001;
    private static final String MODEL = "test-model";

    private FakeEmbeddingService embeddingService;
    private VectorSearchService vectorSearchService;

    @BeforeEach
    void setUp() {
        embeddingService = new FakeEmbeddingService();
        vectorSearchService = new VectorSearchService(embeddingService);
    }

    // Reject a missing EmbeddingService dependency
    @Test
    void rejectsNullEmbeddingService() {
        assertThrows(NullPointerException.class,
                () -> new VectorSearchService(null));
    }

    // Reject a null search query
    @Test
    void rejectsNullQuery() {
        assertThrows(IllegalArgumentException.class,
                () -> vectorSearchService.vectorSearch(null, List.of()));
    }

    // Reject an empty search query
    @Test
    void rejectsEmptyQuery() {
        assertThrows(IllegalArgumentException.class,
                () -> vectorSearchService.vectorSearch("", List.of()));
    }

    // Reject a query containing only whitespace
    @Test
    void rejectsBlankQuery() {
        assertThrows(IllegalArgumentException.class,
                () -> vectorSearchService.vectorSearch("   ", List.of()));
    }

    // Reject a null chunk collection
    @Test
    void rejectsNullChunkCollection() {
        assertThrows(IllegalArgumentException.class,
                () -> vectorSearchService.vectorSearch("Stickman", null));
    }

    // Return no results when no chunks are available
    @Test
    void emptyChunkCollectionReturnsEmptyResults() {
        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", List.of());

        assertTrue(results.isEmpty());
    }

    // Avoid unnecessary embedding generation for an empty collection
    @Test
    void emptyCollectionDoesNotGenerateEmbedding() {
        vectorSearchService.vectorSearch("Stickman", List.of());

        assertEquals(0, embeddingService.callCount);
    }

    // Verify that the actual search query reaches EmbeddingService
    @Test
    void passesQueryToEmbeddingService() {
        vectorSearchService.vectorSearch(
                "Where did Stickman escape?",
                List.of(createChunk(0, List.of(1.0, 0.0, 0.0)))
        );

        assertEquals(
                "Where did Stickman escape?",
                embeddingService.lastQuery
        );
    }

    // Generate the query embedding only once per search
    @Test
    void generatesQueryEmbeddingOnlyOnce() {
        List<Chunk> chunks = List.of(
                createChunk(0, List.of(1.0, 0.0, 0.0)),
                createChunk(1, List.of(0.0, 1.0, 0.0)),
                createChunk(2, List.of(0.0, 0.0, 1.0))
        );

        vectorSearchService.vectorSearch("Stickman", chunks);

        assertEquals(1, embeddingService.callCount);
    }

    // Verify that a single valid chunk produces one result
    @Test
    void returnsResultForSingleChunk() {
        List<Chunk> chunks = List.of(
                createChunk(0, List.of(1.0, 0.0, 0.0))
        );

        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", chunks);

        assertEquals(1, results.size());
        assertEquals(1.0, results.getFirst().score(), DELTA);
    }

    // Verify that source metadata is preserved in SearchResult
    @Test
    void preservesChunkMetadata() {
        Chunk chunk = new Chunk(
                "document-42",
                "stickman.txt",
                3,
                "The stickman escaped from prison.",
                List.of(1.0, 0.0, 0.0),
                MODEL
        );

        SearchResult result = vectorSearchService
                .vectorSearch("Prison escape", List.of(chunk))
                .getFirst();

        assertEquals("document-42", result.documentId());
        assertEquals("stickman.txt", result.fileName());
        assertEquals("The stickman escaped from prison.", result.text());
        assertEquals(Integer.valueOf(3), result.chunkIndex());
        assertEquals(1.0, result.score(), DELTA);
    }

    // Verify descending ranking using predictable similarity scores
    @Test
    void ranksResultsByDescendingSimilarity() {
        List<Chunk> chunks = List.of(
                createChunk(0, List.of(0.0, 1.0, 0.0)),
                createChunk(1, List.of(1.0, 0.0, 0.0)),
                createChunk(2, List.of(1.0, 1.0, 0.0))
        );

        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", chunks);

        assertEquals(3, results.size());

        assertEquals(Integer.valueOf(1), results.get(0).chunkIndex());
        assertEquals(Integer.valueOf(2), results.get(1).chunkIndex());
        assertEquals(Integer.valueOf(0), results.get(2).chunkIndex());

        assertEquals(1.0, results.get(0).score(), DELTA);
        assertEquals(0.707106781, results.get(1).score(), DELTA);
        assertEquals(0.0, results.get(2).score(), DELTA);
    }

    // Verify that only the five highest-scoring chunks are returned
    @Test
    void returnsOnlyTopFiveResults() {
        List<Chunk> chunks = List.of(
                createChunk(0, List.of(-1.0, 0.0, 0.0)),
                createChunk(1, List.of(0.0, 1.0, 0.0)),
                createChunk(2, List.of(1.0, 3.0, 0.0)),
                createChunk(3, List.of(1.0, 2.0, 0.0)),
                createChunk(4, List.of(1.0, 1.0, 0.0)),
                createChunk(5, List.of(2.0, 1.0, 0.0)),
                createChunk(6, List.of(1.0, 0.0, 0.0))
        );

        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", chunks);

        assertEquals(5, results.size());

        List<Integer> indices = results.stream()
                .map(SearchResult::chunkIndex)
                .toList();

        assertEquals(List.of(6, 5, 4, 3, 2), indices);
    }

    // Return all valid results when fewer than five are available
    @Test
    void returnsAllResultsWhenFewerThanFiveExist() {
        List<Chunk> chunks = List.of(
                createChunk(0, List.of(1.0, 0.0, 0.0)),
                createChunk(1, List.of(1.0, 1.0, 0.0))
        );

        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", chunks);

        assertEquals(2, results.size());
    }

    // Skip null chunks without interrupting the search
    @Test
    void skipsNullChunks() {
        List<Chunk> chunks = Arrays.asList(
                null,
                createChunk(1, List.of(1.0, 0.0, 0.0))
        );

        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", chunks);

        assertEquals(1, results.size());
        assertEquals(Integer.valueOf(1), results.getFirst().chunkIndex());
    }

    // Skip chunks without an embedding
    @Test
    void skipsMissingEmbeddings() {
        assertInvalidChunkIsSkipped(createChunk(0, null));
    }

    // Skip embeddings generated using a different model
    @Test
    void skipsDifferentEmbeddingModels() {
        Chunk incompatible = new Chunk(
                "document-1",
                "stickman.txt",
                0,
                "Stickman's previous adventure.",
                List.of(1.0, 0.0, 0.0),
                "different-model"
        );

        assertInvalidChunkIsSkipped(incompatible);
    }

    // Skip chunks without embedding model metadata
    @Test
    void skipsMissingEmbeddingModel() {
        Chunk incompatible = new Chunk(
                "document-1",
                "stickman.txt",
                0,
                "Stickman's previous adventure.",
                List.of(1.0, 0.0, 0.0),
                null
        );

        assertInvalidChunkIsSkipped(incompatible);
    }

    // Skip embeddings with incompatible dimensions
    @Test
    void skipsIncompatibleDimensions() {
        assertInvalidChunkIsSkipped(
                createChunk(0, List.of(1.0, 0.0))
        );
    }

    // Skip empty embedding vectors
    @Test
    void skipsEmptyEmbeddings() {
        assertInvalidChunkIsSkipped(
                createChunk(0, List.of())
        );
    }

    // Skip embeddings containing invalid numeric values
    @Test
    void skipsInvalidNumericValues() {
        assertInvalidChunkIsSkipped(
                createChunk(0, List.of(Double.NaN, 0.0, 0.0))
        );

        assertInvalidChunkIsSkipped(
                createChunk(0, List.of(Double.POSITIVE_INFINITY, 0.0, 0.0))
        );

        assertInvalidChunkIsSkipped(
                createChunk(0, Arrays.asList(null, 0.0, 0.0))
        );
    }

    // Skip embeddings with zero magnitude
    @Test
    void skipsZeroMagnitudeEmbeddings() {
        assertInvalidChunkIsSkipped(
                createChunk(0, List.of(0.0, 0.0, 0.0))
        );
    }

    // Return no results when every stored chunk is incompatible
    @Test
    void returnsEmptyResultsWhenAllChunksAreInvalid() {
        List<Chunk> chunks = List.of(
                createChunk(0, null),
                createChunk(1, List.of(1.0, 0.0)),
                createChunk(2, List.of(0.0, 0.0, 0.0))
        );

        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", chunks);

        assertTrue(results.isEmpty());
    }

    // Propagate query embedding failures to the caller
    @Test
    void propagatesEmbeddingServiceFailure() {
        EmbeddingService failingService = new EmbeddingService() {
            @Override
            public List<Double> generateEmbedding(String text) {
                throw new IllegalStateException(
                        "Failed to communicate with Ollama."
                );
            }
        };

        VectorSearchService service =
                new VectorSearchService(failingService);

        List<Chunk> chunks = List.of(
                createChunk(0, List.of(1.0, 0.0, 0.0))
        );

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.vectorSearch("Stickman", chunks)
        );

        assertEquals(
                "Failed to communicate with Ollama.",
                exception.getMessage()
        );
    }

    // Create test chunks with consistent source and model metadata
    private Chunk createChunk(int index, List<Double> embedding) {
        return new Chunk(
                "document-1",
                "stickman.txt",
                index,
                "Stickman's adventure, part " + index,
                embedding,
                MODEL
        );
    }

    // Verify that an invalid chunk does not prevent valid results
    private void assertInvalidChunkIsSkipped(Chunk invalidChunk) {
        List<Chunk> chunks = List.of(
                invalidChunk,
                createChunk(1, List.of(1.0, 0.0, 0.0))
        );

        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", chunks);

        assertEquals(1, results.size());
        assertEquals(Integer.valueOf(1), results.getFirst().chunkIndex());
    }

    /**
     * Provides predictable query embeddings without contacting Ollama.
     * Tracks calls to verify efficient embedding generation.
     */
    private static class FakeEmbeddingService extends EmbeddingService {

        private int callCount;
        private String lastQuery;

        @Override
        public List<Double> generateEmbedding(String text) {
            callCount++;
            lastQuery = text;

            return List.of(1.0, 0.0, 0.0);
        }

        @Override
        public String getModel() {
            return MODEL;
        }
    }
}