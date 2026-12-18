package org.stickman.chunking;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.stickman.model.Chunk;
import org.stickman.mongos.MongoConnection;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests MongoDB storage and retrieval of document chunks,
 * including filtering and validation.
 */
class ChunkRepositoryTest {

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
                            List.of(0.1, 0.2, 0.3),
                            "embeddinggemma"
                    ),
                    new Chunk(
                            documentId,
                            "guide.txt",
                            1,
                            "Second chunk",
                            List.of(0.4, 0.5, 0.6),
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
                            List.of(0.1, 0.2),
                            "embeddinggemma"
                    ),
                    new Chunk(
                            documentId,
                            "test.txt",
                            1,
                            "Chunk B",
                            List.of(0.3, 0.4),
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
                            List.of(0.1, 0.2),
                            "embeddinggemma"
                    ),
                    new Chunk(
                            documentId,
                            "notes.md",
                            1,
                            "Second section",
                            List.of(0.3, 0.4),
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
}