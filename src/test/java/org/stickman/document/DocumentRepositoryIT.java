package org.stickman.document;

import com.mongodb.client.ClientSession;
import com.mongodb.client.model.Filters;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.stickman.connection.MongoConnection;
import org.stickman.util.HashUtil;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for MongoDB document storage,
 * retrieval, updates, validation and metadata mapping.
 */
class DocumentRepositoryIT {

    @Test
    void shouldSaveDocument() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            DocumentModel document = new DocumentModel(
                    "test.txt",
                    "test/" + UUID.randomUUID() + ".txt",
                    "Hello MongoDB",
                    UUID.randomUUID().toString(),
                    Instant.now()
            );

            String id = null;

            try {
                id = repository.save(document);

                assertNotNull(id);

            } finally {
                if (id != null) {
                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq("_id", new ObjectId(id))
                            );
                }
            }
        }
    }

    @Test
    void shouldFindDocumentById() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            DocumentModel document = new DocumentModel(
                    "guide.txt",
                    "test/" + UUID.randomUUID() + ".txt",
                    "MongoDB stores documents",
                    UUID.randomUUID().toString(),
                    Instant.now()
            );

            String id = null;

            try {
                id = repository.save(document);

                DocumentModel found = repository.findById(id);

                assertNotNull(found);

                assertEquals(
                        "guide.txt",
                        found.getFileName()
                );

                assertEquals(
                        "MongoDB stores documents",
                        found.getContent()
                );

            } finally {
                if (id != null) {
                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq("_id", new ObjectId(id))
                            );
                }
            }
        }
    }

    @Test
    void shouldReturnNullForUnknownDocumentId() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            String unknownId =
                    new ObjectId().toHexString();

            DocumentModel found =
                    repository.findById(unknownId);

            assertNull(found);
        }
    }

    @Test
    void shouldSaveAndFindDocumentById() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            DocumentModel document = new DocumentModel();

            document.setFileName("test.txt");
            document.setFilePath("test/" + UUID.randomUUID() + ".txt");
            document.setContent("Hello MongoDB");
            document.setHash("abc123");
            document.setLastModified(Instant.now());

            String id = null;

            try {
                id = repository.save(document);

                DocumentModel found = repository.findById(id);

                assertNotNull(found);

                assertEquals(
                        "test.txt",
                        found.getFileName()
                );

                assertEquals(
                        "Hello MongoDB",
                        found.getContent()
                );

                assertEquals(
                        "abc123",
                        found.getHash()
                );

            } finally {
                if (id != null) {
                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq("_id", new ObjectId(id))
                            );
                }
            }
        }
    }

    @Test
    void shouldHandleMissingLastModified() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            DocumentModel document = new DocumentModel();

            document.setFileName("test.txt");
            document.setFilePath(
                    "test/" + UUID.randomUUID() + ".txt"
            );
            document.setContent("No timestamp");
            document.setHash(UUID.randomUUID().toString());

            String id = null;

            try {
                id = repository.save(document);

                DocumentModel found = repository.findById(id);

                assertNotNull(found);

                assertEquals(
                        "test.txt",
                        found.getFileName()
                );

                assertNull(found.getLastModified());

            } finally {
                if (id != null) {
                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq("_id", new ObjectId(id))
                            );
                }
            }
        }
    }

    @Test
    void shouldFindDocumentByHash() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            String hash = UUID.randomUUID().toString();

            DocumentModel document = new DocumentModel(
                    "guide.txt",
                    "docs/" + UUID.randomUUID() + ".txt",
                    "MongoDB content",
                    hash,
                    Instant.now()
            );

            String id = null;

            try {
                id = repository.save(document);

                DocumentModel found = repository.findByHash(hash);

                assertNotNull(found);

                assertEquals(
                        hash,
                        found.getHash()
                );

                assertEquals(
                        "guide.txt",
                        found.getFileName()
                );

            } finally {
                if (id != null) {
                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq("_id", new ObjectId(id))
                            );
                }
            }
        }
    }

    @Test
    void shouldReturnNullForUnknownHash() {

        try (MongoConnection connection =
                     new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase());

            DocumentModel found =
                    repository.findByHash(
                            UUID.randomUUID().toString()
                    );

            assertNull(found);
        }
    }

    @Test
    void shouldFindDocumentByFilePath() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            String filePath =
                    "docs/" + UUID.randomUUID() + ".txt";

            DocumentModel document = new DocumentModel(
                    "guide.txt",
                    filePath,
                    "MongoDB content",
                    UUID.randomUUID().toString(),
                    Instant.now()
            );

            String id = null;

            try {
                id = repository.save(document);

                DocumentModel found =
                        repository.findByFilePath(filePath);

                assertNotNull(found);

                assertEquals(
                        filePath,
                        found.getFilePath()
                );

                assertEquals(
                        "guide.txt",
                        found.getFileName()
                );

            } finally {
                if (id != null) {
                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq("_id", new ObjectId(id))
                            );
                }
            }
        }
    }

    @Test
    void shouldReturnNullForUnknownFilePath() {

        try (MongoConnection connection =
                     new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase());

            DocumentModel found =
                    repository.findByFilePath(
                            "does/not/exist.txt"
                    );

            assertNull(found);
        }
    }

    @Test
    void shouldUpdateDocument() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            DocumentModel document = new DocumentModel(
                    "guide.txt",
                    "docs/" + UUID.randomUUID() + ".txt",
                    "Old content",
                    UUID.randomUUID().toString(),
                    Instant.now()
            );

            String id = null;

            try {
                id = repository.save(document);

                DocumentModel saved = repository.findById(id);

                assertNotNull(saved);

                saved.setContent("Updated content");

                boolean updated = repository.update(saved);

                assertTrue(updated);

                DocumentModel found = repository.findById(id);

                assertNotNull(found);

                assertEquals(
                        "Updated content",
                        found.getContent()
                );

            } finally {
                if (id != null) {
                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq("_id", new ObjectId(id))
                            );
                }
            }
        }
    }

    @Test
    void shouldReturnFalseWhenDocumentDoesNotExist() {

        try (MongoConnection connection =
                     new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase()
                    );

            DocumentModel document =
                    new DocumentModel();

            document.setId(
                    new ObjectId().toHexString()
            );

            document.setFileName(
                    "missing.txt"
            );

            document.setFilePath(
                    "missing.txt"
            );

            document.setContent(
                    "Missing"
            );

            document.setHash(
                    UUID.randomUUID().toString()
            );

            boolean updated =
                    repository.update(document);

            assertFalse(updated);
        }
    }

    @Test
    void shouldThrowExceptionWhenIdIsNull() {

        try (MongoConnection connection =
                     new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase()
                    );

            DocumentModel document =
                    new DocumentModel();

            assertThrows(
                    IllegalArgumentException.class,
                    () -> repository.update(document)
            );
        }
    }

    @Test
    void shouldRejectNullSessionWhenUpdatingDocument() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            DocumentModel document = new DocumentModel();

            assertThrows(
                    IllegalArgumentException.class,
                    () -> repository.update(null, document)
            );
        }
    }

    @Test
    void shouldRejectNullSessionWhenSavingDocument() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            DocumentModel document = new DocumentModel();

            assertThrows(
                    IllegalArgumentException.class,
                    () -> repository.save(null, document)
            );
        }
    }

    @Test
    void shouldRejectNullDocumentIdWhenSavingWithSession() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            DocumentModel document = new DocumentModel();

            try (ClientSession session =
                         connection.getClient().startSession()) {

                assertThrows(
                        IllegalArgumentException.class,
                        () -> repository.save(
                                session,
                                document,
                                null
                        )
                );
            }
        }
    }

    /**
     * Verifies that chunk content metadata is persisted
     * and restored when reading a document.
     */
    @Test
    void shouldSaveAndRetrieveChunksContentHash() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            String content = "Test content for chunk metadata";
            String hash = HashUtil.sha256(content);

            DocumentModel document = new DocumentModel(
                    "chunk-metadata-test.txt",
                    "chunk-metadata-" + UUID.randomUUID() + ".txt",
                    content,
                    hash,
                    Instant.now()
            );

            document.setChunksContentHash(hash);

            String documentId = null;

            try {
                documentId = repository.save(document);

                DocumentModel found =
                        repository.findById(documentId);

                assertNotNull(found);

                assertEquals(
                        hash,
                        found.getChunksContentHash()
                );

            } finally {
                if (documentId != null) {
                    connection.getDatabase()
                            .getCollection("documents")
                            .deleteOne(
                                    Filters.eq(
                                            "_id",
                                            new ObjectId(documentId)
                                    )
                            );
                }
            }
        }
    }

}