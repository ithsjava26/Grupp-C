package org.stickman.documents;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.bson.types.ObjectId;
import java.util.Date;

/**
 * Repository for managing documents in the MongoDB database.
 * All MongoDB operations are performed through this class.
 */

public class DocumentRepository {

    private final MongoCollection<Document> collection;

    public DocumentRepository(MongoDatabase database) {
        this.collection =
                database.getCollection("documents");
    }

    public MongoCollection<Document> getCollection() {
        return collection;
    }

    /**
     *  Method to save a document model to the database
     *  with all necessary fields. Special case for handling last modified date.
     */
    public String save(DocumentModel documentModel) {

        Document document = new Document()
                .append("fileName", documentModel.getFileName())
                .append("filePath", documentModel.getFilePath())
                .append("content", documentModel.getContent())
                .append("hash", documentModel.getHash());

        //If documentModel has a last modified date, convert it to Date object and add it to the document
        if (documentModel.getLastModified() != null) {
            document.append("lastModified", Date.from(documentModel.getLastModified()));
        }

        collection.insertOne(document);

        //Get the ObjectId of the inserted document, and finally return it as a HexString
        ObjectId id =
                document.getObjectId("_id");

        return id.toHexString();
    }

    /**
     *  Method to find a document model by its id. If the document is not found, return null.
     *  Otherwise, return the document model with all necessary mapped fields.
     */
    public DocumentModel findById(String id) {

        Document document =
                collection.find(Filters
                                .eq("_id", new ObjectId(id)))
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

        Date lastModified =
                document.getDate("lastModified");

        //Converts lastModified from Date to Instant
        if (lastModified != null) {
            result.setLastModified(
                    lastModified.toInstant()
            );
        }

        return result;
    }

    /**
     *  Method to find a document model by its hash. If the document is not found, return null.
     *  Otherwise, return the document model with all necessary mapped fields.
     */
    public DocumentModel findByHash(String hash) {

        Document document =
                collection.find(Filters
                        .eq("hash", hash))
                        .first();

        if (document == null) {
            return null;
        }

        DocumentModel result =
                new DocumentModel();

        result.setId(
                document.getObjectId("_id")
                        .toHexString()
        );

        result.setFileName(
                document.getString("fileName")
        );

        result.setFilePath(
                document.getString("filePath")
        );

        result.setContent(
                document.getString("content")
        );

        result.setHash(
                document.getString("hash")
        );

        Date lastModified =
                document.getDate("lastModified");

        //Converts lastModified from Date to Instant
        if (lastModified != null) {
            result.setLastModified(
                    lastModified.toInstant()
            );
        }

        return result;
    }

    /**
     *  Method to find a document model by its file path. If the document is not found, return null.
     *  Otherwise, return the document model with all necessary mapped fields.
     */
    public DocumentModel findByFilePath(String filePath) {

        Document document = collection.find(Filters
                .eq("filePath", filePath))
                .first();

        if (document == null) {
            return null;
        }

        DocumentModel result = new DocumentModel();

        result.setId(
                document.getObjectId("_id")
                        .toHexString()
        );

        result.setFileName(
                document.getString("fileName")
        );

        result.setFilePath(
                document.getString("filePath")
        );

        result.setContent(
                document.getString("content")
        );

        result.setHash(
                document.getString("hash")
        );

        Date lastModified =
                document.getDate("lastModified");

        //Converts lastModified from Date to Instant
        if (lastModified != null) {
            result.setLastModified(
                    lastModified.toInstant()
            );
        }

        return result;
    }

    /**
     *  Method to update document model using its ID.
     *  If the document is found and updated -> return true.
     *  Otherwise -> return false.
     *  Should throw exception when trying to update document with null/empty ID
     */
    public boolean update(DocumentModel documentModel) {

        if (documentModel.getId() == null) {
            throw new IllegalArgumentException(
                    "Document id cannot be null"
            );
        }

        Document updates = new Document()
                .append("fileName",
                        documentModel.getFileName())
                .append("filePath",
                        documentModel.getFilePath())
                .append("content",
                        documentModel.getContent())
                .append("hash",
                        documentModel.getHash());

        if (documentModel.getLastModified() != null) {

            updates.append(
                    "lastModified",
                    Date.from(
                            documentModel.getLastModified()
                    )
            );
        }

        UpdateResult result =
                collection.updateOne(
                        Filters.eq(
                                "_id",
                                new ObjectId(
                                        documentModel.getId()
                                )
                        ),
                        new Document(
                                "$set",
                                updates
                        )
                );

        return result.getMatchedCount() > 0;
    }

}
