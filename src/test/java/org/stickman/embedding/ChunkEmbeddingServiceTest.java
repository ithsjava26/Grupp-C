package org.stickman.embedding;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.stickman.chunking.ChunkService;
import org.stickman.model.Chunk;

import java.util.List;
import java.util.StringJoiner;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the combination of chunking and embedding generation
 * without requiring a running Ollama instance.
 */
class ChunkEmbeddingServiceTest {

    private ChunkEmbeddingService service;

    @BeforeEach
    void setUp() {
        service = new ChunkEmbeddingService(
                new ChunkService(),
                new FakeEmbeddingService()
        );
    }

    // Verify that null document IDs are rejected
    @Test
    void shouldRejectNullDocumentId() {
        assertThrows(IllegalArgumentException.class, () ->
                service.generateChunkEmbeddings(null, "test.txt", "Some text"));
    }

    // Verify that blank document IDs are rejected
    @Test
    void shouldRejectBlankDocumentId() {
        assertThrows(IllegalArgumentException.class, () ->
                service.generateChunkEmbeddings(" ", "test.txt", "Some text"));
    }

    // Verify that null file names are rejected
    @Test
    void shouldRejectNullFileName() {
        assertThrows(IllegalArgumentException.class, () ->
                service.generateChunkEmbeddings("doc-001", null, "Some text"));
    }

    // Verify that blank file names are rejected
    @Test
    void shouldRejectBlankFileName() {
        assertThrows(IllegalArgumentException.class, () ->
                service.generateChunkEmbeddings("doc-001", " ", "Some text"));
    }

    // Verify that null content is rejected
    @Test
    void shouldRejectNullContent() {
        assertThrows(IllegalArgumentException.class, () ->
                service.generateChunkEmbeddings("doc-001", "test.txt", null));
    }

    // Verify that empty content is rejected
    @Test
    void shouldRejectEmptyContent() {
        assertThrows(IllegalArgumentException.class, () ->
                service.generateChunkEmbeddings("doc-001", "test.txt", ""));
    }

    // Verify that whitespace-only content is rejected
    @Test
    void shouldRejectBlankContent() {
        assertThrows(IllegalArgumentException.class, () ->
                service.generateChunkEmbeddings("doc-001", "test.txt", " \n\t "));
    }

    // Verify that a short document produces a single chunk
    @Test
    void shouldGenerateSingleChunkForShortDocument() {
        List<Chunk> chunks = service.generateChunkEmbeddings(
                "doc-001", "test.txt", "The stickman escaped again."
        );

        assertEquals(1, chunks.size());
    }

    // Verify that a longer document produces multiple chunks
    @Test
    void shouldGenerateMultipleChunksForLongDocument() {
        List<Chunk> chunks = service.generateChunkEmbeddings(
                "doc-001", "test.txt", generateText(650)
        );

        assertEquals(3, chunks.size());
    }

    // Verify that all chunks retain their source document metadata
    @Test
    void shouldPreserveDocumentMetadata() {
        List<Chunk> chunks = service.generateChunkEmbeddings(
                "doc-001", "stickman.txt", generateText(650)
        );

        for (Chunk chunk : chunks) {
            assertEquals("doc-001", chunk.documentId());
            assertEquals("stickman.txt", chunk.fileName());
        }
    }

    // Verify that chunk indices are sequential and start at zero
    @Test
    void shouldAssignSequentialChunkIndices() {
        List<Chunk> chunks = service.generateChunkEmbeddings(
                "doc-001", "test.txt", generateText(650)
        );

        for (int i = 0; i < chunks.size(); i++) {
            assertEquals(i, chunks.get(i).chunkIndex());
        }
    }

    // Verify that the original chunk text is preserved
    @Test
    void shouldPreserveChunkText() {
        String content = generateText(650);

        List<String> expectedChunks =
                new ChunkService().chunkText(content);

        List<Chunk> chunks = service.generateChunkEmbeddings(
                "doc-001", "test.txt", content
        );

        assertEquals(expectedChunks.size(), chunks.size());

        for (int i = 0; i < chunks.size(); i++) {
            assertEquals(expectedChunks.get(i), chunks.get(i).text());
        }
    }

    // Verify that every chunk receives its corresponding embedding
    @Test
    void shouldGenerateEmbeddingForEachChunk() {
        List<Chunk> chunks = service.generateChunkEmbeddings(
                "doc-001", "test.txt", generateText(650)
        );

        for (Chunk chunk : chunks) {
            List<Double> expectedEmbedding =
                    new FakeEmbeddingService().generateEmbedding(chunk.text());

            assertEquals(expectedEmbedding, chunk.embedding());
        }
    }

    // Verify that the configured embedding model is stored
    @Test
    void shouldPreserveEmbeddingModel() {
        List<Chunk> chunks = service.generateChunkEmbeddings(
                "doc-001", "test.txt", generateText(650)
        );

        for (Chunk chunk : chunks) {
            assertEquals("test-model", chunk.embeddingModel());
        }
    }

    // Verify that embedding generation failures propagate to the caller
    @Test
    void shouldPropagateEmbeddingFailure() {
        EmbeddingService failingService = new FakeEmbeddingService() {
            @Override
            public List<Double> generateEmbedding(String text) {
                throw new IllegalStateException("Embedding generation failed.");
            }
        };

        ChunkEmbeddingService failingChunkService =
                new ChunkEmbeddingService(new ChunkService(), failingService);

        assertThrows(IllegalStateException.class, () ->
                failingChunkService.generateChunkEmbeddings(
                        "doc-001", "test.txt", generateText(650)
                ));
    }

    // Verify that processing stops if a later chunk fails
    @Test
    void shouldStopProcessingWhenEmbeddingFails() {
        int[] calls = {0};

        EmbeddingService failingService = new FakeEmbeddingService() {
            @Override
            public List<Double> generateEmbedding(String text) {
                calls[0]++;

                if (calls[0] == 2) {
                    throw new IllegalStateException("Second embedding failed.");
                }

                return super.generateEmbedding(text);
            }
        };

        ChunkEmbeddingService failingChunkService =
                new ChunkEmbeddingService(new ChunkService(), failingService);

        assertThrows(IllegalStateException.class, () ->
                failingChunkService.generateChunkEmbeddings(
                        "doc-001", "test.txt", generateText(650)
                ));

        assertEquals(2, calls[0]);
    }

    // Generate predictable text with unique words
    private String generateText(int wordCount) {
        StringJoiner text = new StringJoiner(" ");

        for (int i = 1; i <= wordCount; i++) {
            text.add("word" + i);
        }

        return text.toString();
    }

    // Simulate embedding generation without making HTTP requests
    private static class FakeEmbeddingService extends EmbeddingService {

        @Override
        public List<Double> generateEmbedding(String text) {
            return List.of(
                    (double) text.length(),
                    (double) text.hashCode(),
                    1.0
            );
        }

        @Override
        public String getModel() {
            return "test-model";
        }
    }
}