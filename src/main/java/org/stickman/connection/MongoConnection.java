package org.stickman.connection;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

public class MongoConnection implements AutoCloseable {

    // Connects directly to the local Docker replica set.
    private static final String CONNECTION_STRING =
            "mongodb://localhost:27017/?replicaSet=rs0&directConnection=true";

    private static final String DATABASE_NAME =
            "nosql_project";

    private final MongoClient client;
    private final MongoDatabase database;

    public MongoConnection() {
        this.client =
                MongoClients.create(CONNECTION_STRING);
        this.database =
                client.getDatabase(DATABASE_NAME);
    }

    public MongoDatabase getDatabase() {
        return database;
    }

    public String getDatabaseName() {
        return database.getName();
    }

    public MongoClient getClient() {
        return client;
    }

    @Override
    public void close() {
        client.close();
    }

}