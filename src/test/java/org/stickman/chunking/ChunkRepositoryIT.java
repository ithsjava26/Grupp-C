package org.stickman.chunking;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.stickman.model.Chunk;
import org.stickman.connection.MongoConnection;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for MongoDB chunk storage, retrieval,
 * replacement and validation of stored documents.
 */
class ChunkRepositoryIT {

    @Test
    void shouldSaveMultipleChunks() {

        String documentId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("chunks");

            List<Chunk> chunks = List.of(
                    new Chunk(
                            documentId,
                            "guide.txt",
                            0,
                            "First chunk",
                            new float[]{0.1f, 0.2f, 0.3f},
                            "embeddinggemma"
                    ),
                    new Chunk(
                            documentId,
                            "guide.txt",
                            1,
                            "Second chunk",
                            new float[]{0.4f, 0.5f, 0.6f},
                            "embeddinggemma"
                    )
            );

            try {
                repository.saveAll(chunks);

                long count = collection.countDocuments(
                        Filters.eq("documentId", documentId)
                );

                assertEquals(2, count);

            } finally {
                collection.deleteMany(
                        Filters.eq("documentId", documentId)
                );
            }
        }
    }

    @Test
    void shouldFindAllChunks() {

        String documentId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("chunks");

            List<Chunk> chunks = List.of(
                    new Chunk(
                            documentId,
                            "test.txt",
                            0,
                            "Chunk A",
                            new float[]{0.1f, 0.2f},
                            "embeddinggemma"
                    ),
                    new Chunk(
                            documentId,
                            "test.txt",
                            1,
                            "Chunk B",
                            new float[]{0.3f, 0.4f},
                            "embeddinggemma"
                    )
            );

            try {
                repository.saveAll(chunks);

                List<Chunk> found = repository.findAll();

                List<Chunk> matching = found.stream()
                        .filter(chunk ->
                                documentId.equals(chunk.documentId()))
                        .toList();

                assertEquals(2, matching.size());

                assertTrue(
                        matching.stream().anyMatch(chunk ->
                                chunk.text().equals("Chunk A"))
                );

                assertTrue(
                        matching.stream().anyMatch(chunk ->
                                chunk.text().equals("Chunk B"))
                );

            } finally {
                collection.deleteMany(
                        Filters.eq("documentId", documentId)
                );
            }
        }
    }

    @Test
    void shouldFindChunksByDocumentId() {

        String documentId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("chunks");

            List<Chunk> chunks = List.of(
                    new Chunk(
                            documentId,
                            "notes.md",
                            0,
                            "First section",
                            new float[]{0.1f, 0.2f},
                            "embeddinggemma"
                    ),
                    new Chunk(
                            documentId,
                            "notes.md",
                            1,
                            "Second section",
                            new float[]{0.3f, 0.4f},
                            "embeddinggemma"
                    )
            );

            try {
                repository.saveAll(chunks);

                List<Chunk> found =
                        repository.findByDocumentId(documentId);

                assertEquals(2, found.size());

                assertEquals(0, found.get(0).chunkIndex());
                assertEquals(1, found.get(1).chunkIndex());

                assertEquals(
                        "First section",
                        found.get(0).text()
                );

                assertEquals(
                        "Second section",
                        found.get(1).text()
                );

                assertEquals(
                        "embeddinggemma",
                        found.get(0).embeddingModel()
                );

            } finally {
                collection.deleteMany(
                        Filters.eq("documentId", documentId)
                );
            }
        }
    }

    @Test
    void shouldReturnEmptyListForUnknownDocumentId() {

        String unknownId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            List<Chunk> found =
                    repository.findByDocumentId(unknownId);

            assertNotNull(found);
            assertTrue(found.isEmpty());
        }
    }

    @Test
    void shouldNotFailWhenSavingEmptyList() {

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            assertDoesNotThrow(
                    () -> repository.saveAll(List.of())
            );
        }
    }

    @Test
    void shouldRejectNullChunkList() {

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            assertThrows(
                    NullPointerException.class,
                    () -> repository.saveAll(null)
            );
        }
    }

    @Test
    void shouldRejectBlankDocumentId() {

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            assertThrows(
                    IllegalArgumentException.class,
                    () -> repository.findByDocumentId("")
            );
        }
    }

    @Test
    void shouldRejectNullDocumentId() {

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            assertThrows(
                    IllegalArgumentException.class,
                    () -> repository.findByDocumentId(null)
            );
        }
    }

    @Test
    void shouldReplaceExistingChunks() {

        String documentId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("chunks");

            List<Chunk> oldChunks = List.of(
                    new Chunk(
                            documentId,
                            "guide.txt",
                            0,
                            "Old content A",
                            new float[]{0.1f, 0.2f},
                            "embeddinggemma"
                    ),
                    new Chunk(
                            documentId,
                            "guide.txt",
                            1,
                            "Old content B",
                            new float[]{0.3f, 0.4f},
                            "embeddinggemma"
                    )
            );

            List<Chunk> newChunks = List.of(
                    new Chunk(
                            documentId,
                            "guide.txt",
                            0,
                            "Updated content",
                            new float[]{0.5f, 0.6f},
                            "embeddinggemma"
                    )
            );

            try {
                repository.saveAll(oldChunks);

                repository.replaceByDocumentId(
                        documentId,
                        newChunks
                );

                List<Chunk> found =
                        repository.findByDocumentId(documentId);

                assertEquals(1, found.size());

                assertEquals(
                        "Updated content",
                        found.getFirst().text()
                );

                assertArrayEquals(
                        new float[]{0.5f, 0.6f},
                        found.getFirst().embedding()
                );

            } finally {
                collection.deleteMany(
                        Filters.eq("documentId", documentId)
                );
            }
        }
    }

    @Test
    void shouldNotReplaceChunksFromOtherDocuments() {

        String firstId = UUID.randomUUID().toString();
        String secondId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("chunks");

            try {
                repository.saveAll(List.of(
                        new Chunk(
                                firstId,
                                "first.txt",
                                0,
                                "First document",
                                new float[]{0.1f, 0.2f},
                                "embeddinggemma"
                        ),
                        new Chunk(
                                secondId,
                                "second.txt",
                                0,
                                "Second document",
                                new float[]{0.3f, 0.4f},
                                "embeddinggemma"
                        )
                ));

                repository.replaceByDocumentId(
                        firstId,
                        List.of(
                                new Chunk(
                                        firstId,
                                        "first.txt",
                                        0,
                                        "Updated first document",
                                        new float[]{0.5f, 0.6f},
                                        "embeddinggemma"
                                )
                        )
                );

                List<Chunk> secondDocument =
                        repository.findByDocumentId(secondId);

                assertEquals(1, secondDocument.size());

                assertEquals(
                        "Second document",
                        secondDocument.getFirst().text()
                );

            } finally {
                collection.deleteMany(
                        Filters.in(
                                "documentId",
                                List.of(firstId, secondId)
                        )
                );
            }
        }
    }

    @Test
    void shouldRemoveChunksWhenReplacementListIsEmpty() {

        String documentId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("chunks");

            try {
                repository.saveAll(List.of(
                        new Chunk(
                                documentId,
                                "guide.txt",
                                0,
                                "Existing chunk",
                                new float[]{0.1f, 0.2f},
                                "embeddinggemma"
                        )
                ));

                repository.replaceByDocumentId(
                        documentId,
                        List.of()
                );

                assertTrue(
                        repository.findByDocumentId(documentId).isEmpty()
                );

            } finally {
                collection.deleteMany(
                        Filters.eq("documentId", documentId)
                );
            }
        }
    }

    @Test
    void shouldRejectChunksWithWrongDocumentId() {

        String documentId = UUID.randomUUID().toString();
        String wrongId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("chunks");

            try {
                repository.saveAll(List.of(
                        new Chunk(
                                documentId,
                                "test.txt",
                                0,
                                "Original chunk",
                                new float[]{0.1f, 0.2f},
                                "embeddinggemma"
                        )
                ));

                List<Chunk> invalidChunks = List.of(
                        new Chunk(
                                wrongId,
                                "test.txt",
                                0,
                                "Invalid replacement",
                                new float[]{0.3f, 0.4f},
                                "embeddinggemma"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> repository.replaceByDocumentId(
                                documentId,
                                invalidChunks
                        )
                );

                List<Chunk> found =
                        repository.findByDocumentId(documentId);

                assertEquals(1, found.size());

                assertEquals(
                        "Original chunk",
                        found.getFirst().text()
                );

            } finally {
                collection.deleteMany(
                        Filters.eq("documentId", documentId)
                );
            }
        }
    }

    @Test
    void shouldRejectNullSessionWhenSavingChunks() {

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            assertThrows(
                    IllegalArgumentException.class,
                    () -> repository.saveAll(null, List.of())
            );
        }
    }

    @Test
    void shouldRejectNullSessionWhenReplacingChunks() {

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            assertThrows(
                    IllegalArgumentException.class,
                    () -> repository.replaceByDocumentId(
                            null,
                            UUID.randomUUID().toString(),
                            List.of()
                    )
            );
        }
    }

    /**
     * Verifies that chunks without a chunk index are skipped.
     */
    @Test
    void shouldSkipChunkWithMissingChunkIndex() {

        String documentId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("chunks");

            try {
                repository.saveAll(List.of(
                        new Chunk(
                                documentId,
                                "valid.txt",
                                0,
                                "Valid chunk",
                                new float[]{0.1f, 0.2f},
                                "embeddinggemma"
                        )
                ));

                // Insert a malformed document without chunkIndex.
                collection.insertOne(
                        new Document("documentId", documentId)
                                .append("fileName", "invalid.txt")
                                .append("text", "Invalid chunk")
                                .append("embedding", List.of(0.1, 0.2))
                                .append("embeddingModel", "embeddinggemma")
                );

                List<Chunk> found =
                        repository.findByDocumentId(documentId);

                assertEquals(1, found.size());
                assertEquals("Valid chunk", found.getFirst().text());

            } finally {
                collection.deleteMany(
                        Filters.eq("documentId", documentId)
                );
            }
        }
    }

    /**
     * Verifies that chunks with invalid field types are skipped.
     */
    @Test
    void shouldSkipChunkWithInvalidFieldType() {

        String documentId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("chunks");

            try {
                collection.insertOne(
                        new Document("documentId", documentId)
                                .append("fileName", "invalid.txt")
                                .append("chunkIndex", "not-a-number")
                                .append("text", "Invalid chunk")
                                .append("embedding", List.of(0.1, 0.2))
                                .append("embeddingModel", "embeddinggemma")
                );

                assertDoesNotThrow(
                        () -> repository.findByDocumentId(documentId)
                );

                assertTrue(
                        repository.findByDocumentId(documentId).isEmpty()
                );

            } finally {
                collection.deleteMany(
                        Filters.eq("documentId", documentId)
                );
            }
        }
    }

    /**
     * Verifies that chunks with invalid embeddings are skipped.
     */
    @Test
    void shouldSkipChunkWithInvalidEmbedding() {

        String documentId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("chunks");

            try {
                collection.insertOne(
                        new Document("documentId", documentId)
                                .append("fileName", "invalid.txt")
                                .append("chunkIndex", 0)
                                .append("text", "Invalid embedding")
                                .append("embedding", List.of("invalid", "values"))
                                .append("embeddingModel", "embeddinggemma")
                );

                List<Chunk> found =
                        repository.findByDocumentId(documentId);

                assertTrue(found.isEmpty());

            } finally {
                collection.deleteMany(
                        Filters.eq("documentId", documentId)
                );
            }
        }
    }

    /**
     * Verifies that findAll skips malformed documents
     * while returning valid chunks.
     */
    @Test
    void shouldContinueReadingValidChunksAfterMalformedDocument() {

        String documentId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            ChunkRepository repository =
                    new ChunkRepository(connection.getDatabase());

            MongoCollection<Document> collection =
                    connection.getDatabase().getCollection("chunks");

            try {
                repository.saveAll(List.of(
                        new Chunk(
                                documentId,
                                "test.txt",
                                0,
                                "Valid chunk A",
                                new float[]{0.1f, 0.2f},
                                "embeddinggemma"
                        )
                ));

                collection.insertOne(
                        new Document("documentId", documentId)
                                .append("fileName", "invalid.txt")
                                .append("text", "Malformed chunk")
                );

                repository.saveAll(List.of(
                        new Chunk(
                                documentId,
                                "test.txt",
                                1,
                                "Valid chunk B",
                                new float[]{0.3f, 0.4f},
                                "embeddinggemma"
                        )
                ));

                List<Chunk> matching = repository.findAll()
                        .stream()
                        .filter(chunk ->
                                documentId.equals(chunk.documentId()))
                        .toList();

                assertEquals(2, matching.size());

                assertTrue(matching.stream().anyMatch(
                        chunk -> chunk.text().equals("Valid chunk A")
                ));

                assertTrue(matching.stream().anyMatch(
                        chunk -> chunk.text().equals("Valid chunk B")
                ));

            } finally {
                collection.deleteMany(
                        Filters.eq("documentId", documentId)
                );
            }
        }
    }


    @Test
    void shouldPreserveFloatEmbeddingOnRoundTrip() {
        String documentId = UUID.randomUUID().toString();
        float[] embedding = {0.1f, -0.2f, 0.0f, Float.MIN_VALUE, Float.MAX_VALUE};

        try (MongoConnection connection = new MongoConnection()) {
            ChunkRepository repository = new ChunkRepository(connection.getDatabase());
            MongoCollection<Document> collection = connection.getDatabase().getCollection("chunks");

            try {
                repository.saveAll(List.of(new Chunk(documentId, "test.txt", 0,
                        "Valid chunk", embedding, "embeddinggemma")));

                List<Chunk> found = repository.findByDocumentId(documentId);
                assertEquals(1, found.size());
                assertArrayEquals(embedding, found.getFirst().embedding());

                Document stored = collection.find(Filters.eq("documentId", documentId)).first();
                assertNotNull(stored);
                List<Double> values = stored.getList("embedding", Double.class);
                assertEquals(embedding.length, values.size());
                for (int i = 0; i < embedding.length; i++) {
                    assertEquals((double) embedding[i], values.get(i).doubleValue());
                }
            } finally {
                collection.deleteMany(Filters.eq("documentId", documentId));
            }
        }
    }

    @Test
    void shouldReadExistingBsonDoubleEmbedding() {
        String documentId = UUID.randomUUID().toString();
        try (MongoConnection connection = new MongoConnection()) {
            ChunkRepository repository = new ChunkRepository(connection.getDatabase());
            MongoCollection<Document> collection = connection.getDatabase().getCollection("chunks");
            try {
                collection.insertOne(embeddingDocument(documentId, List.of(0.1, -0.2, 0.3)));
                List<Chunk> found = repository.findByDocumentId(documentId);
                assertEquals(1, found.size());
                assertArrayEquals(new float[]{0.1f, -0.2f, 0.3f}, found.getFirst().embedding());
            } finally {
                collection.deleteMany(Filters.eq("documentId", documentId));
            }
        }
    }

    @Test
    void shouldSkipEmbeddingWithFloatOverflow() {
        assertStoredEmbeddingIsSkipped(List.of(0.1, 1e40));
    }

    @Test
    void shouldSkipEmbeddingWithNullNumericValue() {
        assertStoredEmbeddingIsSkipped(java.util.Arrays.asList(0.1, null));
    }

    private void assertStoredEmbeddingIsSkipped(List<Double> embedding) {
        String documentId = UUID.randomUUID().toString();
        try (MongoConnection connection = new MongoConnection()) {
            ChunkRepository repository = new ChunkRepository(connection.getDatabase());
            MongoCollection<Document> collection = connection.getDatabase().getCollection("chunks");
            try {
                collection.insertOne(embeddingDocument(documentId, embedding));
                assertTrue(repository.findByDocumentId(documentId).isEmpty());
            } finally {
                collection.deleteMany(Filters.eq("documentId", documentId));
            }
        }
    }

    private Document embeddingDocument(String documentId, List<Double> embedding) {
        return new Document("documentId", documentId)
                .append("fileName", "test.txt")
                .append("chunkIndex", 0)
                .append("text", "Test chunk")
                .append("embedding", embedding)
                .append("embeddingModel", "embeddinggemma");
    }
}
