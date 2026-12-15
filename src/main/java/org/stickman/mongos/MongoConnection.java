package org.stickman.mongos;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

public class MongoConnection {

    private static final String CONNECTION_STRING =
            "mongodb://localhost:27017";

    private static final String DATABASE_NAME =
            "nosql_project";

    private final MongoDatabase database;

    public MongoConnection() {

        MongoClient client =
                MongoClients.create(CONNECTION_STRING);

        this.database =
                client.getDatabase(DATABASE_NAME);
    }

    public MongoDatabase getDatabase() {
        return database;
    }

}