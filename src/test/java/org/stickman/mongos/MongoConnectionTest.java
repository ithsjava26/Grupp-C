package org.stickman.mongos;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MongoConnectionTest {

    //Control that the database object was actually created
    @Test
    void shouldConnectToMongoDatabase() {

        MongoConnection connection =
                new MongoConnection();

        assertNotNull(connection);
    }

    //Control that the database was returned correctly.
    @Test
    void shouldReturnDatabase() {

        MongoConnection connection =
                new MongoConnection();

        assertNotNull(
                connection.getDatabase()
        );
    }

    //Control that it is using the correct database with the correct name.
    @Test
    void shouldUseCorrectDatabaseName() {

        MongoConnection connection =
                new MongoConnection();

        assertEquals(
                "nosql_project",
                connection.getDatabaseName()
        );
    }

}