package org.stickman.embedding;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

public class EmbeddingService {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI endpoint;
    private final String model;
    private final Duration requestTimeout;

    private static final int EXPECTED_DIMENSION = 768;

    // Default constructor used by the application
    public EmbeddingService() {
        this(
                URI.create("http://localhost:11434/api/embed"),
                System.getenv().getOrDefault("EMBEDDING_MODEL", "embeddinggemma"),
                Duration.ofSeconds(10),
                Duration.ofSeconds(120)
        );
    }

    // Configurable constructor that also allows isolated testing
    EmbeddingService(URI endpoint, String model,
                     Duration connectTimeout, Duration requestTimeout) {

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .build();

        // Reject null values when deserializing primitive arrays
        this.objectMapper = new ObjectMapper()
                .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES);

        this.endpoint = endpoint;
        this.model = model;
        this.requestTimeout = requestTimeout;
    }

    public float[] generateEmbedding(String text) {

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text cannot be empty.");
        }

        EmbeddingRequest request = new EmbeddingRequest(model, text);

        try {
            // Serialize request into JSON
            String json = objectMapper.writeValueAsString(request);

            // Build HTTP request
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(endpoint)
                    .timeout(requestTimeout)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            // Send HTTP request
            HttpResponse<String> response = httpClient.send(
                    httpRequest,
                    HttpResponse.BodyHandlers.ofString()
            );

            // Validate HTTP response
            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                        "Ollama returned HTTP status " + response.statusCode());
            }

            // Deserialize JSON response
            EmbeddingResponse embeddingResponse = objectMapper.readValue(
                    response.body(), EmbeddingResponse.class);

            // Validate response
            if (embeddingResponse == null
                    || embeddingResponse.embeddings() == null
                    || embeddingResponse.embeddings().length == 0) {
                throw new IllegalStateException("No embeddings returned.");
            }

            // Extract the first embedding vector
            float[] embedding = embeddingResponse.embeddings()[0];

            // Validate embedding dimension
            if (embedding == null || embedding.length == 0) {
                throw new IllegalStateException("Empty embedding vector.");
            }

            if (model.equals("embeddinggemma")
                    && embedding.length != EXPECTED_DIMENSION) {
                throw new IllegalStateException(
                        "Unexpected embedding dimension: " + embedding.length);
            }

            // Ensure that all vector values are valid, finite numbers
            for (float value : embedding) {
                if (!Float.isFinite(value)) {
                    throw new IllegalStateException(
                            "Embedding contains invalid numeric values.");
                }
            }

            return embedding;

        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to process JSON.", e);

        } catch (HttpTimeoutException e) {
            throw new IllegalStateException("Ollama request timed out.", e);

        } catch (IOException e) {
            throw new IllegalStateException("Failed to communicate with Ollama.", e);

        } catch (InterruptedException e) {
            // Restore the interrupted status
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Embedding request interrupted.", e);
        }
    }

    // Expose the configured model name for chunk metadata
    public String getModel() {
        return model;
    }
}