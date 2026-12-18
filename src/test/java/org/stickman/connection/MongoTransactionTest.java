package org.stickman.connection;

import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Integration tests verifying MongoDB transaction support
 * across multiple collections.
 */
class MongoTransactionTest {

    private MongoConnection connection;
    private MongoDatabase database;
    private MongoCollection<Document> documents;
    private MongoCollection<Document> chunks;

    /**
     * Creates an isolated database for each test.
     */
    @BeforeEach
    void setUp() {
        connection = new MongoConnection();

        database = connection.getClient().getDatabase(
                "transaction_test_" + UUID.randomUUID());

        database.createCollection("documents");
        database.createCollection("chunks");

        documents = database.getCollection("documents");
        chunks = database.getCollection("chunks");
    }

    /**
     * Removes the temporary test database and closes the connection.
     */
    @AfterEach
    void tearDown() {
        if (connection != null) {
            try {
                if (database != null) {
                    database.drop();
                }
            } finally {
                connection.close();
            }
        }
    }

    /**
     * Verifies that a committed transaction persists changes
     * across both collections.
     */
    @Test
    void shouldCommitChangesAcrossCollections() {
        try (ClientSession session = connection.getClient().startSession()) {
            session.startTransaction();

            documents.insertOne(session,
                    new Document("name", "test.txt"));

            chunks.insertOne(session,
                    new Document("text", "Test content"));

            session.commitTransaction();
        }

        assertEquals(1, documents.countDocuments());
        assertEquals(1, chunks.countDocuments());
    }

    /**
     * Verifies that an aborted transaction discards changes
     * across both collections.
     */
    @Test
    void shouldRollBackChangesAcrossCollections() {
        try (ClientSession session = connection.getClient().startSession()) {
            session.startTransaction();

            documents.insertOne(session,
                    new Document("name", "test.txt"));

            chunks.insertOne(session,
                    new Document("text", "Test content"));

            assertEquals(1, documents.countDocuments(session));
            assertEquals(1, chunks.countDocuments(session));

            session.abortTransaction();
        }

        assertEquals(0, documents.countDocuments());
        assertEquals(0, chunks.countDocuments());
    }
}