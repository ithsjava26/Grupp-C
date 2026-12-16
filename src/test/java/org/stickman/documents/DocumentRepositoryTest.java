package org.stickman.documents;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.stickman.mongos.MongoConnection;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the DocumentRepository class.
 * What this verifies:
 * • Repository saves correctly ✅
 * • MongoDB generates an ID ✅
 * • The ID is returned ✅
 * • Document can be found by ID  ✅
 * • The document can be retrieved again ✅
 * • Should return null when document is not found ✅
 * • Can handle case when lastModified is not set, instead of setting it to null ✅
 * • Document can be found by Hash  ✅
 * • Document can be found by FilePath  ✅
 * • The MongoDB ↔ DocumentModel mapping works
 */

class DocumentRepositoryTest {

    @Test
    void shouldSaveDocument() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            DocumentModel document =
                    new DocumentModel(
                            "test.txt",
                            "test/" + UUID.randomUUID() + ".txt",
                            "Hello MongoDB",
                            UUID.randomUUID().toString(),
                            Instant.now()
                    );

            String id = repository.save(document);

            assertNotNull(id);
        }
    }

    @Test
    void shouldFindDocumentById() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(connection.getDatabase());

            DocumentModel document =
                    new DocumentModel(
                            "guide.txt",
                            "test/" + UUID.randomUUID() + ".txt",
                            "MongoDB stores documents",
                            UUID.randomUUID().toString(),
                            Instant.now()
                    );

            String id = repository.save(document);

            DocumentModel found =
                    repository.findById(id);

            assertNotNull(found);

            assertEquals(
                    "guide.txt",
                    found.getFileName()
            );

            assertEquals(
                    "MongoDB stores documents",
                    found.getContent()
            );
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

        try (MongoConnection connection =
                     new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase());

            DocumentModel document =
                    new DocumentModel();

            document.setFileName("test.txt");
            document.setFilePath("docs/test.txt");
            document.setContent("Hello MongoDB");
            document.setHash("abc123");
            document.setLastModified(Instant.now());

            String id =
                    repository.save(document);

            DocumentModel found =
                    repository.findById(id);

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
        }
    }

    @Test
    void shouldHandleMissingLastModified() {

        try (MongoConnection connection = new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase()
                    );

            DocumentModel document =
                    new DocumentModel();

            document.setFileName("test.txt");
            document.setFilePath(
                    "test/" + UUID.randomUUID() + ".txt"
            );
            document.setContent("No timestamp");
            document.setHash(
                    UUID.randomUUID().toString()
            );

            //No lastModified is set here
            String id = repository.save(document);

            DocumentModel found =
                    repository.findById(id);

            assertNotNull(found);

            assertEquals(
                    "test.txt",
                    found.getFileName()
            );

            assertNull(
                    found.getLastModified()
            );
        }
    }

    @Test
    void shouldFindDocumentByHash() {

        try (MongoConnection connection =
                     new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase());

            String hash =
                    UUID.randomUUID().toString();

            DocumentModel document =
                    new DocumentModel(
                            "guide.txt",
                            "docs/guide.txt",
                            "MongoDB content",
                            hash,
                            Instant.now()
                    );

            repository.save(document);

            DocumentModel found =
                    repository.findByHash(hash);

            assertNotNull(found);

            assertEquals(
                    hash,
                    found.getHash()
            );

            assertEquals(
                    "guide.txt",
                    found.getFileName()
            );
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

        try (MongoConnection connection =
                     new MongoConnection()) {

            DocumentRepository repository =
                    new DocumentRepository(
                            connection.getDatabase());

            String filePath =
                    "docs/" + UUID.randomUUID() + ".txt";

            DocumentModel document =
                    new DocumentModel(
                            "guide.txt",
                            filePath,
                            "MongoDB content",
                            UUID.randomUUID().toString(),
                            Instant.now()
                    );

            repository.save(document);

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

}