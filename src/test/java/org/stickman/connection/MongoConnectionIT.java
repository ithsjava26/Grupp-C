package org.stickman.connection;

import com.mongodb.client.MongoCollection;
import org.bson.Document;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;

/**
 * Integration tests for MongoDB connection,
 * database access and basic CRUD operations.
 */
class MongoConnectionIT {

    private static final String COLLECTION_NAME = "test_documents";

    @Test
    void shouldCreateMongoConnection() {

        try (MongoConnection connection = new MongoConnection()) {

            assertNotNull(connection);
        }
    }

    @Test
    void shouldReturnDatabase() {

        try (MongoConnection connection = new MongoConnection()) {

            assertNotNull(connection.getDatabase());
        }
    }

    @Test
    void shouldUseCorrectDatabaseName() {

        try (MongoConnection connection = new MongoConnection()) {

            assertEquals(
                    "nosql_project",
                    connection.getDatabaseName()
            );
        }
    }

    @Test
    void shouldGetCollection() {

        try (MongoConnection connection = new MongoConnection()) {

            MongoCollection<Document> collection =
                    connection.getDatabase()
                            .getCollection(COLLECTION_NAME);

            assertNotNull(collection);
        }
    }

    @Test
    void shouldInsertDocument() {

        String testId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            MongoCollection<Document> collection =
                    connection.getDatabase()
                            .getCollection(COLLECTION_NAME);

            try {
                Document document = new Document()
                        .append("testId", testId)
                        .append("name", "Nanga");

                collection.insertOne(document);

                long count = collection.countDocuments(
                        new Document("testId", testId)
                );

                assertEquals(1, count);

            } finally {
                collection.deleteOne(
                        new Document("testId", testId)
                );
            }
        }
    }

    @Test
    void shouldFindInsertedDocument() {

        String testId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            MongoCollection<Document> collection =
                    connection.getDatabase()
                            .getCollection(COLLECTION_NAME);

            try {
                Document document = new Document()
                        .append("testId", testId)
                        .append("name", "Nanga");

                collection.insertOne(document);

                Document foundDocument =
                        collection.find(
                                new Document("testId", testId)
                        ).first();

                assertNotNull(foundDocument);

                assertEquals(
                        "Nanga",
                        foundDocument.getString("name")
                );

            } finally {
                collection.deleteOne(
                        new Document("testId", testId)
                );
            }
        }
    }

    @Test
    void shouldDeleteDocument() {

        String testId = UUID.randomUUID().toString();

        try (MongoConnection connection = new MongoConnection()) {

            MongoCollection<Document> collection =
                    connection.getDatabase()
                            .getCollection(COLLECTION_NAME);

            Document document = new Document()
                    .append("testId", testId)
                    .append("name", "Nanga");

            collection.insertOne(document);

            collection.deleteOne(
                    new Document("testId", testId)
            );

            long count = collection.countDocuments(
                    new Document("testId", testId)
            );

            assertEquals(0, count);
        }
    }

    @Test
    void shouldListDatabaseNames() {

        try (MongoConnection connection = new MongoConnection()) {

            long count =
                    connection.getClient()
                            .listDatabaseNames()
                            .into(new java.util.ArrayList<>())
                            .size();

            assertTrue(count > 0);
        }
    }
}