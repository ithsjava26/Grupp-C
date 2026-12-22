package org.stickman.search;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.stickman.chunking.ChunkRepository;
import org.stickman.embedding.EmbeddingService;
import org.stickman.model.Chunk;
import org.stickman.model.SearchResult;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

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
        vectorSearchService = new VectorSearchService(
                embeddingService, List::of
        );
    }

    // Reject a missing EmbeddingService dependency
    @Test
    void rejectsNullEmbeddingService() {
        assertThrows(NullPointerException.class,
                () -> new VectorSearchService(null, List::of));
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
                List.of(createChunk(0, new float[]{1.0f, 0.0f, 0.0f}))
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
                createChunk(0, new float[]{1.0f, 0.0f, 0.0f}),
                createChunk(1, new float[]{0.0f, 1.0f, 0.0f}),
                createChunk(2, new float[]{0.0f, 0.0f, 1.0f})
        );

        vectorSearchService.vectorSearch("Stickman", chunks);

        assertEquals(1, embeddingService.callCount);
    }

    // Verify that a single valid chunk produces one result
    @Test
    void returnsResultForSingleChunk() {
        List<Chunk> chunks = List.of(
                createChunk(0, new float[]{1.0f, 0.0f, 0.0f})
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
                new float[]{1.0f, 0.0f, 0.0f},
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
                createChunk(0, new float[]{1.0f, 2.0f, 0.0f}),
                createChunk(1, new float[]{1.0f, 0.0f, 0.0f}),
                createChunk(2, new float[]{1.0f, 1.0f, 0.0f})
        );

        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", chunks);

        assertEquals(3, results.size());

        assertEquals(Integer.valueOf(1), results.get(0).chunkIndex());
        assertEquals(Integer.valueOf(2), results.get(1).chunkIndex());
        assertEquals(Integer.valueOf(0), results.get(2).chunkIndex());

        assertEquals(1.0, results.get(0).score(), DELTA);
        assertEquals(0.707106781, results.get(1).score(), DELTA);
        assertEquals(0.447213595, results.get(2).score(), DELTA);
    }

    // Verify that only the five highest-scoring chunks are returned
    @Test
    void returnsOnlyTopFiveResults() {
        List<Chunk> chunks = List.of(
                createChunk(0, new float[]{1.0f, 3.0f, 0.0f}),
                createChunk(1, new float[]{1.0f, 2.0f, 0.0f}),
                createChunk(2, new float[]{1.0f, 1.0f, 0.0f}),
                createChunk(3, new float[]{2.0f, 1.0f, 0.0f}),
                createChunk(4, new float[]{3.0f, 1.0f, 0.0f}),
                createChunk(5, new float[]{4.0f, 1.0f, 0.0f}),
                createChunk(6, new float[]{1.0f, 0.0f, 0.0f})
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
                createChunk(0, new float[]{1.0f, 0.0f, 0.0f}),
                createChunk(1, new float[]{1.0f, 1.0f, 0.0f})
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
                createChunk(1, new float[]{1.0f, 0.0f, 0.0f})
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
                new float[]{1.0f, 0.0f, 0.0f},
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
                new float[]{1.0f, 0.0f, 0.0f},
                null
        );

        assertInvalidChunkIsSkipped(incompatible);
    }

    // Skip embeddings with incompatible dimensions
    @Test
    void skipsIncompatibleDimensions() {
        assertInvalidChunkIsSkipped(
                createChunk(0, new float[]{1.0f, 0.0f})
        );
    }

    // Skip empty embedding vectors
    @Test
    void skipsEmptyEmbeddings() {
        assertInvalidChunkIsSkipped(
                createChunk(0, new float[0])
        );
    }

    // Skip embeddings containing invalid numeric values
    @Test
    void skipsInvalidNumericValues() {
        assertInvalidChunkIsSkipped(
                createChunk(0, new float[]{Float.NaN, 0.0f, 0.0f})
        );

        assertInvalidChunkIsSkipped(
                createChunk(0, new float[]{
                        Float.POSITIVE_INFINITY, 0.0f, 0.0f
                })
        );

        assertInvalidChunkIsSkipped(
                createChunk(0, new float[]{
                        Float.NEGATIVE_INFINITY, 0.0f, 0.0f
                })
        );
    }

    // Skip embeddings with zero magnitude
    @Test
    void skipsZeroMagnitudeEmbeddings() {
        assertInvalidChunkIsSkipped(
                createChunk(0, new float[]{0.0f, 0.0f, 0.0f})
        );
    }

    // Return no results when every stored chunk is incompatible
    @Test
    void returnsEmptyResultsWhenAllChunksAreInvalid() {
        List<Chunk> chunks = List.of(
                createChunk(0, null),
                createChunk(1, new float[]{1.0f, 0.0f}),
                createChunk(2, new float[]{0.0f, 0.0f, 0.0f})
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
            public float[] generateEmbedding(String text) {
                throw new IllegalStateException(
                        "Failed to communicate with Ollama."
                );
            }
        };

        VectorSearchService service =
                new VectorSearchService(failingService, List::of);

        List<Chunk> chunks = List.of(
                createChunk(0, new float[]{1.0f, 0.0f, 0.0f})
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

    // Reject a missing ChunkRepository dependency
    @Test
    void rejectsNullChunkRepository() {
        assertThrows(NullPointerException.class,
                () -> new VectorSearchService(
                        embeddingService, (ChunkRepository) null
                ));
    }

    // Reject a missing chunk supplier
    @Test
    void rejectsNullChunkSupplier() {
        assertThrows(NullPointerException.class,
                () -> new VectorSearchService(
                        embeddingService, (Supplier<List<Chunk>>) null
                ));
    }

    // Retrieve and rank chunks through the supplied chunk collection
    @Test
    void searchesSuppliedChunks() {
        VectorSearchService service = new VectorSearchService(
                embeddingService,
                () -> List.of(
                        createChunk(0, new float[]{1.0f, 1.0f, 0.0f}),
                        createChunk(1, new float[]{1.0f, 0.0f, 0.0f})
                )
        );

        List<SearchResult> results = service.vectorSearch("Stickman");

        assertEquals(2, results.size());
        assertEquals(Integer.valueOf(1), results.getFirst().chunkIndex());
        assertEquals(1, embeddingService.callCount);
    }

    // Avoid embedding generation when no stored chunks exist
    @Test
    void emptyStorageReturnsEmptyResults() {
        assertTrue(vectorSearchService.vectorSearch("Stickman").isEmpty());
        assertEquals(0, embeddingService.callCount);
    }

    // Propagate storage failures without generating an embedding
    @Test
    void propagatesStorageFailure() {
        VectorSearchService service = new VectorSearchService(
                embeddingService,
                () -> {
                    throw new IllegalStateException(
                            "Failed to retrieve chunks from MongoDB"
                    );
                }
        );

        assertThrows(IllegalStateException.class,
                () -> service.vectorSearch("Stickman"));

        assertEquals(0, embeddingService.callCount);
    }

    // Validate the query before retrieving stored chunks
    @Test
    void validatesQueryBeforeRetrievingChunks() {
        VectorSearchService service = new VectorSearchService(
                embeddingService,
                () -> {
                    fail("Storage should not be accessed for invalid queries.");
                    return List.of();
                }
        );

        assertThrows(IllegalArgumentException.class,
                () -> service.vectorSearch(null));

        assertThrows(IllegalArgumentException.class,
                () -> service.vectorSearch(""));

        assertThrows(IllegalArgumentException.class,
                () -> service.vectorSearch("   "));
    }

    // Retrieve fresh chunks for every search
    @Test
    void retrievesFreshChunksForEverySearch() {
        List<Chunk> storedChunks = new java.util.ArrayList<>();

        VectorSearchService service = new VectorSearchService(
                embeddingService, () -> storedChunks
        );

        assertTrue(service.vectorSearch("Stickman").isEmpty());

        storedChunks.add(
                createChunk(0, new float[]{1.0f, 0.0f, 0.0f})
        );

        assertEquals(1, service.vectorSearch("Stickman").size());
    }

    // Create test chunks with consistent source and model metadata
    private Chunk createChunk(int index, float[] embedding) {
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
                createChunk(1, new float[]{1.0f, 0.0f, 0.0f})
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
        public float[] generateEmbedding(String text) {
            callCount++;
            lastQuery = text;

            return new float[]{1.0f, 0.0f, 0.0f};
        }

        @Override
        public String getModel() {
            return MODEL;
        }
    }

    // Verify that results below the similarity threshold are excluded
    @Test
    void filtersResultsBelowSimilarityThreshold() {
        List<Chunk> chunks = List.of(
                createChunk(0, new float[]{1.0f, 0.0f, 0.0f}),
                createChunk(1, new float[]{1.0f, 3.0f, 0.0f}),
                createChunk(2, new float[]{1.0f, 4.0f, 0.0f}),
                createChunk(3, new float[]{0.0f, 1.0f, 0.0f}),
                createChunk(4, new float[]{-1.0f, 0.0f, 0.0f})
        );

        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", chunks);

        assertEquals(2, results.size());
        assertEquals(Integer.valueOf(0), results.get(0).chunkIndex());
        assertEquals(Integer.valueOf(1), results.get(1).chunkIndex());
    }

    // Verify that valid chunks can produce no qualifying search results
    @Test
    void returnsEmptyListWhenAllScoresAreBelowThreshold() {
        List<Chunk> chunks = List.of(
                createChunk(0, new float[]{1.0f, 4.0f, 0.0f}),
                createChunk(1, new float[]{0.0f, 1.0f, 0.0f}),
                createChunk(2, new float[]{-1.0f, 0.0f, 0.0f})
        );

        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", chunks);

        assertTrue(results.isEmpty());
    }

    // Verify that scores immediately above and below the threshold
// are retained and excluded respectively
    @Test
    void filtersResultsNearSimilarityThreshold() {
        List<Chunk> chunks = List.of(
                createChunk(0, new float[]{1.0f, 3.42f, 0.0f}),
                createChunk(1, new float[]{1.0f, 3.44f, 0.0f})
        );

        List<SearchResult> results =
                vectorSearchService.vectorSearch("Stickman", chunks);

        assertEquals(1, results.size());
        assertEquals(Integer.valueOf(0), results.getFirst().chunkIndex());
        assertTrue(results.getFirst().score() >= 0.28);
    }
}