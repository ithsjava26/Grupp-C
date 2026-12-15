package org.stickman.embedding;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class EmbeddingServiceIT {

    private final EmbeddingService service = new EmbeddingService();

    @Test
    void shouldGenerateEmbedding() {
        List<Double> embedding = service.generateEmbedding(
                "The cat is sleeping on the sofa.");

        assertNotNull(embedding);
        assertFalse(embedding.isEmpty());
    }

    @Test
    void shouldReturnCorrectVectorDimension() {
        List<Double> embedding = service.generateEmbedding(
                "The cat is sleeping on the sofa.");

        assertEquals(768, embedding.size());
    }

    @Test
    void shouldGenerateEmbeddingForSwedishText() {
        List<Double> embedding = service.generateEmbedding(
                "Katten ligger och sover på soffan.");

        assertNotNull(embedding);
        assertEquals(768, embedding.size());
    }

    @Test
    void shouldReturnFiniteNumericValues() {
        List<Double> embedding = service.generateEmbedding(
                "This is a test document.");

        // Ensure that every value is a valid, finite number
        assertTrue(embedding.stream().allMatch(
                value -> value != null && Double.isFinite(value)));
    }

    @Test
    void shouldGenerateDifferentEmbeddingsForDifferentTexts() {
        List<Double> first = service.generateEmbedding(
                "The cat is sleeping on the sofa.");

        List<Double> second = service.generateEmbedding(
                "The database stores customer information.");

        assertNotEquals(first, second);
    }
}