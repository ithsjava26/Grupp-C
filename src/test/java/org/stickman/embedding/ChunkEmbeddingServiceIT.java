package org.stickman.embedding;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.stickman.chunking.ChunkService;
import org.stickman.model.Chunk;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the complete chunking and embedding pipeline
 * using a running Ollama instance with EmbeddingGemma.
 */
class ChunkEmbeddingServiceIT {

    private ChunkEmbeddingService service;

    private static final String CONTENT = """
            The stickman escaped from prison by digging a tunnel.
            He used a spoon stolen from the prison cafeteria.
            Nobody suspected that he was planning an escape.
            """.repeat(25);

    @BeforeEach
    void setUp() {
        service = new ChunkEmbeddingService(
                new ChunkService(),
                new EmbeddingService()
        );
    }

    // Verify that a longer document produces correctly sized embedded chunks
    @Test
    void shouldGenerateEmbeddedChunksForLongDocument() {
        List<Chunk> chunks = service.generateChunkEmbeddings(
                "test-doc-001",
                "stickman-escape.txt",
                CONTENT
        );

        assertEquals(3, chunks.size());

        assertEquals(250, countWords(chunks.get(0).text()));
        assertEquals(250, countWords(chunks.get(1).text()));
        assertEquals(210, countWords(chunks.get(2).text()));

        for (int i = 0; i < chunks.size(); i++) {
            Chunk chunk = chunks.get(i);

            assertEquals("test-doc-001", chunk.documentId());
            assertEquals("stickman-escape.txt", chunk.fileName());
            assertEquals(i, chunk.chunkIndex());
            assertEquals("embeddinggemma", chunk.embeddingModel());
            assertEquals(768, chunk.embedding().length);
        }
    }

    // Verify that generated embeddings contain valid numeric values
    @Test
    void shouldGenerateFiniteEmbeddingValues() {
        List<Chunk> chunks = service.generateChunkEmbeddings(
                "test-doc-002",
                "stickman.txt",
                "The stickman is wanted for stealing a spoon."
        );

        assertFalse(chunks.isEmpty());

        for (Chunk chunk : chunks) {
            assertNotNull(chunk.embedding());
            assertTrue(chunk.embedding().length > 0);

            for (float value : chunk.embedding()) {
                assertTrue(Float.isFinite(value));
            }
        }
    }

    // Verify that Swedish documents can also be processed
    @Test
    void shouldGenerateEmbeddedChunksForSwedishDocument() {
        String content = """
                Streckgubben rymde från fängelset genom en tunnel.
                Polisen letar fortfarande efter honom.
                """.repeat(40);

        List<Chunk> chunks = service.generateChunkEmbeddings(
                "test-doc-003", "streckgubben.txt", content
        );

        assertTrue(chunks.size() > 1);

        for (Chunk chunk : chunks) {
            assertEquals(768, chunk.embedding().length);
        }
    }

    // Count words in a generated chunk
    private int countWords(String text) {
        return text.split("\\s+").length;
    }
}