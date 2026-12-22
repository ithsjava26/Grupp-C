package org.stickman.embedding;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class EmbeddingServiceTest {

    private final EmbeddingService service = new EmbeddingService();
    private HttpServer server;

    // INPUT VALIDATION TESTS

    @Test
    void shouldRejectNullInput() {
        assertThrows(IllegalArgumentException.class,
                () -> service.generateEmbedding(null));
    }

    @Test
    void shouldRejectEmptyInput() {
        assertThrows(IllegalArgumentException.class,
                () -> service.generateEmbedding(""));
    }

    @Test
    void shouldRejectWhitespaceInput() {
        assertThrows(IllegalArgumentException.class,
                () -> service.generateEmbedding("   "));
    }

    @Test
    void shouldRejectTabsAndNewlines() {
        assertThrows(IllegalArgumentException.class,
                () -> service.generateEmbedding("\t\n"));
    }

    // HTTP AND CONNECTION TESTS

    @Test
    void shouldHandleHttpError() throws IOException {

        EmbeddingService testService = createTestService(
                500, "Internal Server Error");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        assertEquals("Ollama returned HTTP status 500",
                exception.getMessage());
    }

    @Test
    void shouldHandleConnectionFailure() throws IOException {

        // Create a service connected to a temporary server
        EmbeddingService testService = createTestService(200, "{}");

        // Stop the server before sending the request
        server.stop(0);
        server = null;

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        assertEquals("Failed to communicate with Ollama.",
                exception.getMessage());
    }

    @Test
    void shouldHandleRequestTimeout() throws IOException {

        // Simulate a server that takes too long to respond
        EmbeddingService testService = createTestService(
                200, "{}", 1000);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        assertEquals("Ollama request timed out.",
                exception.getMessage());
    }

    // RESPONSE VALIDATION TESTS

    @Test
    void shouldRejectMalformedJson() throws IOException {

        EmbeddingService testService = createTestService(
                200, "This is not valid JSON");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        assertEquals("Failed to process JSON.",
                exception.getMessage());
    }

    @Test
    void shouldRejectMissingEmbeddings() throws IOException {

        EmbeddingService testService = createTestService(
                200, "{\"model\":\"embeddinggemma\"}");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        assertEquals("No embeddings returned.",
                exception.getMessage());
    }

    @Test
    void shouldRejectEmptyEmbeddings() throws IOException {

        EmbeddingService testService = createTestService(
                200, "{\"embeddings\":[]}");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        assertEquals("No embeddings returned.",
                exception.getMessage());
    }

    // VECTOR VALIDATION TESTS

    @Test
    void shouldRejectEmptyVector() throws IOException {

        EmbeddingService testService = createTestService(
                200, "{\"embeddings\":[[]]}");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        assertEquals("Empty embedding vector.",
                exception.getMessage());
    }

    @Test
    void shouldRejectIncorrectVectorDimension() throws IOException {

        EmbeddingService testService = createTestService(
                200, "{\"embeddings\":[[0.1, 0.2, 0.3]]}");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        assertEquals("Unexpected embedding dimension: 3",
                exception.getMessage());
    }

    @Test
    void shouldRejectNullVector() throws IOException {

        EmbeddingService testService = createTestService(
                200, "{\"embeddings\":[null]}");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        assertEquals("Empty embedding vector.",
                exception.getMessage());
    }

    @Test
    void shouldRejectNullVectorValue() throws IOException {

        // Generate a 768-dimensional vector containing one null value
        String vector = "0.1,".repeat(767) + "null";

        EmbeddingService testService = createTestService(
                200, "{\"embeddings\":[[" + vector + "]]}");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        // Null primitive values are rejected during deserialization
        assertEquals("Failed to process JSON.",
                exception.getMessage());
    }

    @Test
    void shouldRejectNonFiniteVectorValue() throws IOException {

        // The final number exceeds the range of a Java double
        String vector = "0.1,".repeat(767) + "1e309";

        EmbeddingService testService = createTestService(
                200, "{\"embeddings\":[[" + vector + "]]}");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        assertEquals("Embedding contains invalid numeric values.",
                exception.getMessage());
    }

    @Test
    void shouldRejectFloatOverflow() throws IOException {

        // The final number fits within double but exceeds float range
        String vector = "0.1,".repeat(767) + "1e40";

        EmbeddingService testService = createTestService(
                200, "{\"embeddings\":[[" + vector + "]]}");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.generateEmbedding("Test text"));

        assertEquals("Embedding contains invalid numeric values.",
                exception.getMessage());
    }

    // SUCCESSFUL RESPONSE TEST

    @Test
    void shouldReturnValidEmbedding() throws IOException {

        // Generate a valid 768-dimensional vector
        String vector = "0.1,".repeat(767) + "0.2";

        EmbeddingService testService = createTestService(
                200, "{\"embeddings\":[[" + vector + "]]}");

        float[] embedding = testService.generateEmbedding("Test text");

        assertNotNull(embedding);
        assertEquals(768, embedding.length);
        assertEquals(0.1f, embedding[0]);
        assertEquals(0.2f, embedding[embedding.length - 1]);
    }

    // CLEANUP

    // Stop the temporary server after each test
    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    // HELPER METHODS

    // Start a temporary server without an artificial delay
    private EmbeddingService createTestService(
            int statusCode, String responseBody) throws IOException {

        return createTestService(statusCode, responseBody, 0);
    }

    // Start a temporary server with a configurable response and delay
    private EmbeddingService createTestService(
            int statusCode, String responseBody, long delayMillis)
            throws IOException {

        // Port 0 lets the operating system select an available port
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        // Simulate the Ollama embedding endpoint
        server.createContext("/api/embed", exchange -> {

            // Simulate a delayed server response
            if (delayMillis > 0) {
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    exchange.close();
                    return;
                }
            }

            byte[] response = responseBody.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json");

            try {
                exchange.sendResponseHeaders(statusCode, response.length);

                try (var output = exchange.getResponseBody()) {
                    output.write(response);
                }
            } finally {
                exchange.close();
            }
        });

        server.start();

        // Construct the endpoint using the dynamically assigned port
        URI endpoint = URI.create(
                "http://127.0.0.1:" + server.getAddress().getPort() + "/api/embed");

        // Use a shorter timeout when testing delayed responses
        Duration requestTimeout = delayMillis > 0
                ? Duration.ofMillis(200)
                : Duration.ofSeconds(5);

        return new EmbeddingService(
                endpoint,
                "embeddinggemma",
                Duration.ofSeconds(2),
                requestTimeout
        );
    }
}