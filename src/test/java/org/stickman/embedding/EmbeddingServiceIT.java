package org.stickman.embedding;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class EmbeddingServiceIT {

    private final EmbeddingService service = new EmbeddingService();

    @Test
    void shouldGenerateEmbedding() {
        float[] embedding = service.generateEmbedding(
                "The cat is sleeping on the sofa.");

        assertNotNull(embedding);
        assertTrue(embedding.length > 0);
    }

    @Test
    void shouldReturnCorrectVectorDimension() {
        float[] embedding = service.generateEmbedding(
                "The cat is sleeping on the sofa.");

        assertEquals(768, embedding.length);
    }

    @Test
    void shouldGenerateEmbeddingForSwedishText() {
        float[] embedding = service.generateEmbedding(
                "Katten ligger och sover på soffan.");

        assertNotNull(embedding);
        assertEquals(768, embedding.length);
    }

    @Test
    void shouldReturnFiniteNumericValues() {
        float[] embedding = service.generateEmbedding(
                "This is a test document.");

        // Ensure that every value is a valid, finite number
        assertNotNull(embedding);
        assertTrue(embedding.length > 0);

        for (float value : embedding) {
            assertTrue(Float.isFinite(value));
        }
    }

    @Test
    void shouldGenerateDifferentEmbeddingsForDifferentTexts() {
        float[] first = service.generateEmbedding(
                "The cat is sleeping on the sofa.");

        float[] second = service.generateEmbedding(
                "The database stores customer information.");

        // Compare vector contents rather than array references
        assertFalse(Arrays.equals(first, second));
    }
}