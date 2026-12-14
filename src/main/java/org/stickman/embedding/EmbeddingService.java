package org.stickman.embedding;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.List;

public class EmbeddingService {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI endpoint;
    private final String model;

    private static final int EXPECTED_DIMENSION = 768;

    public EmbeddingService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        this.objectMapper = new ObjectMapper();
        this.endpoint = URI.create("http://localhost:11434/api/embed");
        this.model = System.getenv().getOrDefault(
                "EMBEDDING_MODEL", "embeddinggemma");
    }

    public List<Double> generateEmbedding(String text) {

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
                    .timeout(Duration.ofSeconds(120))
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
                    || embeddingResponse.embeddings().isEmpty()) {
                throw new IllegalStateException("No embeddings returned.");
            }

            // Extract the first embedding vector
            List<Double> embedding = embeddingResponse.embeddings().getFirst();

            // Validate embedding dimension
            if (embedding == null || embedding.isEmpty()) {
                throw new IllegalStateException("Empty embedding vector.");
            }

            if (model.equals("embeddinggemma")
                    && embedding.size() != EXPECTED_DIMENSION) {
                throw new IllegalStateException(
                        "Unexpected embedding dimension: " + embedding.size());
            }

            return embedding;

        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to process JSON.", e);

        } catch (HttpTimeoutException e) {
            throw new IllegalStateException("Ollama request timed out.", e);

        } catch (IOException e) {
            throw new IllegalStateException("Failed to communicate with Ollama.", e);

        } catch (InterruptedException e) {      // Restore the interrupted status so the caller can detect it
            Thread.currentThread().interrupt();  // Interrupt the current thread
            throw new IllegalStateException("Embedding request interrupted.", e);
        }
    }
}