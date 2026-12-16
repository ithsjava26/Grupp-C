package org.stickman.documents;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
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

    public DocumentModel findById(String id) {

        Document document =
                collection.find(
                                Filters.eq(
                                        "_id",
                                        new ObjectId(id)))
                        .first();

        if (document == null) {
            return null;
        }

        DocumentModel result =
                new DocumentModel();

        result.setId(
                document.getObjectId("_id")
                        .toHexString());

        result.setFileName(
                document.getString("fileName"));

        result.setFilePath(
                document.getString("filePath"));

        result.setContent(
                document.getString("content"));

        result.setHash(
                document.getString("hash"));

        result.setLastModified(
                document.get("lastModified",
                        java.time.Instant.class));

        return result;
    }

}
