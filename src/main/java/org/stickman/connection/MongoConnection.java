package org.stickman.connection;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

/**
 * Manages the connection to the MongoDB replica set.
 * Provides access to the database and MongoDB client.
 */
public class MongoConnection implements AutoCloseable {

    // Connects directly to the local Docker replica set.
    private static final String CONNECTION_STRING =
            "mongodb://localhost:27017/?replicaSet=rs0&directConnection=true";

    private static final String DATABASE_NAME =
            "nosql_project";

    private final MongoClient client;
    private final MongoDatabase database;

    /**
     * Creates a connection to the local MongoDB replica set.
     */
    public MongoConnection() {
        this.client =
                MongoClients.create(CONNECTION_STRING);
        this.database =
                client.getDatabase(DATABASE_NAME);
    }

    /**
     * Returns the MongoDB database.
     * @return the database instance
     */
    public MongoDatabase getDatabase() {
        return database;
    }

    /**
     * Returns the database name.
     * @return the database name
     */
    public String getDatabaseName() {
        return database.getName();
    }

    /**
     * Returns the MongoDB client used for database operations
     * and transaction sessions.
     * @return the MongoDB client
     */
    public MongoClient getClient() {
        return client;
    }

    /**
     * Closes the MongoDB client connection.
     */
    @Override
    public void close() {
        client.close();
    }

}