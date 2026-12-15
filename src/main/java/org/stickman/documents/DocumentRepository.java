package org.stickman.documents;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

public class DocumentRepository {

    private final MongoCollection<Document> collection;

    public DocumentRepository(MongoDatabase database) {

        this.collection =
                database.getCollection("documents");
    }

    public MongoCollection<Document> getCollection() {
        return collection;
    }

    public void save(Document document) {
        collection.insertOne(document);
    }

}
