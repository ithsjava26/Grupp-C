package org.stickman.documents;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.bson.types.ObjectId;

public class DocumentRepository {

    private final MongoCollection<Document> collection;

    public DocumentRepository(MongoDatabase database) {

        this.collection =
                database.getCollection("documents");
    }

    public MongoCollection<Document> getCollection() {
        return collection;
    }

    public String save(DocumentModel documentModel) {

        Document document = new Document()
                .append("fileName", documentModel.getFileName())
                .append("filePath", documentModel.getFilePath())
                .append("content", documentModel.getContent())
                .append("hash", documentModel.getHash())
                .append("lastModified",
                        documentModel.getLastModified());

        collection.insertOne(document);

        ObjectId id =
                document.getObjectId("_id");

        return id.toHexString();
    }

}
