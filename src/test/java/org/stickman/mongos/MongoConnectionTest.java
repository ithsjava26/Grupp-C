package org.stickman.mongos;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MongoConnectionTest {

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
                            .getCollection("test_documents");

            assertNotNull(collection);
        }
    }

    @Test
    void shouldInsertDocument() {

        try (MongoConnection connection = new MongoConnection()) {

            MongoCollection<Document> collection =
                    connection.getDatabase()
                            .getCollection("test_documents");

            collection.deleteMany(new Document());

            Document testDocument = new Document()
                    .append("name", "Nanga");

            collection.insertOne(testDocument);

            assertEquals(
                    1,
                    collection.countDocuments()
            );
        }
    }

    @Test
    void shouldFindInsertedDocument() {

        try (MongoConnection connection = new MongoConnection()) {

            MongoCollection<Document> collection =
                    connection.getDatabase()
                            .getCollection("test_documents");

            collection.deleteMany(new Document());

            Document testDocument = new Document()
                    .append("name", "Nanga");

            collection.insertOne(testDocument);

            Document foundDocument =
                    collection.find(
                                    new Document("name", "Nanga"))
                            .first();

            assertNotNull(foundDocument);

            assertEquals(
                    "Nanga",
                    foundDocument.getString("name")
            );
        }
    }

    @Test
    void shouldDeleteDocument() {

        try (MongoConnection connection = new MongoConnection()) {

            MongoCollection<Document> collection =
                    connection.getDatabase()
                            .getCollection("test_documents");

            collection.deleteMany(new Document());

            collection.insertOne(
                    new Document("name", "Nanga"));

            collection.deleteOne(
                    new Document("name", "Nanga"));

            assertEquals(
                    0,
                    collection.countDocuments()
            );
        }
    }
}