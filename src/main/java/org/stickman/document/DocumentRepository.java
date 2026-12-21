package org.stickman.document;

import com.mongodb.client.ClientSession;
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

        // Preserve chunk metadata when available.
        if (documentModel.getChunksContentHash() != null) {
            document.append(
                    "chunksContentHash",
                    documentModel.getChunksContentHash()
            );
        }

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
     * Saves a document within an existing MongoDB session.
     *
     * @param session active MongoDB session
     * @param documentModel document to save
     * @return ID of the saved document
     */
    public String save(ClientSession session, DocumentModel documentModel) {

        if (session == null) {
            throw new IllegalArgumentException(
                    "Session cannot be null"
            );
        }

        if (documentModel == null) {
            throw new IllegalArgumentException(
                    "Document cannot be null"
            );
        }

        Document document = new Document()
                .append("fileName", documentModel.getFileName())
                .append("filePath", documentModel.getFilePath())
                .append("content", documentModel.getContent())
                .append("hash", documentModel.getHash());

        if (documentModel.getChunksContentHash() != null) {
            document.append(
                    "chunksContentHash",
                    documentModel.getChunksContentHash()
            );
        }

        if (documentModel.getLastModified() != null) {
            document.append(
                    "lastModified",
                    Date.from(documentModel.getLastModified())
            );
        }

        collection.insertOne(session, document);

        ObjectId id = document.getObjectId("_id");

        return id.toHexString();
    }

    /**
     * Saves a document with a predefined ID
     * within an existing MongoDB session.
     *
     * @param session active MongoDB session
     * @param documentModel document to save
     * @param documentId predefined MongoDB ObjectId
     * @return ID of the saved document
     */
    public String save(ClientSession session, DocumentModel documentModel, ObjectId documentId) {

        if (session == null) {
            throw new IllegalArgumentException(
                    "Session cannot be null"
            );
        }

        if (documentModel == null) {
            throw new IllegalArgumentException(
                    "Document cannot be null"
            );
        }

        if (documentId == null) {
            throw new IllegalArgumentException(
                    "Document ID cannot be null"
            );
        }

        Document document = new Document()
                .append("_id", documentId)
                .append("fileName", documentModel.getFileName())
                .append("filePath", documentModel.getFilePath())
                .append("content", documentModel.getContent())
                .append("hash", documentModel.getHash());

        if (documentModel.getChunksContentHash() != null) {
            document.append(
                    "chunksContentHash",
                    documentModel.getChunksContentHash()
            );
        }

        if (documentModel.getLastModified() != null) {
            document.append(
                    "lastModified",
                    Date.from(documentModel.getLastModified())
            );
        }

        collection.insertOne(session, document);

        return documentId.toHexString();
    }

    /**
     *  Method to find a document model by its id. If the document is not found -> document = null.
     *  Otherwise, return the document model with all necessary mapped fields from mapDocument().
     */
    public DocumentModel findById(String id) {

        Document document =
                collection.find(Filters
                        .eq("_id", new ObjectId(id)))
                        .first();

        return mapDocument(document);
    }

    /**
     *  Method to find a document model by its hash.  If the document is not found -> document = null.
     *  Otherwise, return the document model with all necessary mapped fields from mapDocument().
     */
    public DocumentModel findByHash(String hash) {

        Document document =
                collection.find(Filters
                        .eq("hash", hash))
                        .first();

        return mapDocument(document);
    }

    /**
     *  Method to find a document model by its file path. If the document is not found -> document = null.
     *  Otherwise, return the document model with all necessary mapped fields from mapDocument().
     */
    public DocumentModel findByFilePath(String filePath) {

        Document document =
                collection.find(Filters
                        .eq("filePath", filePath))
                        .first();

        return mapDocument(document);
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

    /**
     * Updates a document within an existing MongoDB session.
     *
     * @param session active MongoDB session
     * @param documentModel document to update
     * @return true if the document was found, otherwise false
     */
    public boolean update(ClientSession session, DocumentModel documentModel) {

        if (session == null) {
            throw new IllegalArgumentException(
                    "Session cannot be null"
            );
        }

        if (documentModel == null ||
                documentModel.getId() == null ||
                documentModel.getId().isBlank()) {
            throw new IllegalArgumentException(
                    "Document and document ID must be valid"
            );
        }

        Document updates = new Document()
                .append("fileName", documentModel.getFileName())
                .append("filePath", documentModel.getFilePath())
                .append("content", documentModel.getContent())
                .append("hash", documentModel.getHash());

        // Include chunk metadata in the transactional update.
        if (documentModel.getChunksContentHash() != null) {
            updates.append(
                    "chunksContentHash",
                    documentModel.getChunksContentHash()
            );
        }

        if (documentModel.getLastModified() != null) {
            updates.append(
                    "lastModified",
                    Date.from(documentModel.getLastModified())
            );
        }

        UpdateResult result = collection.updateOne(
                session,
                Filters.eq(
                        "_id",
                        new ObjectId(documentModel.getId())
                ),
                new Document("$set", updates)
        );

        return result.getMatchedCount() > 0;
    }

    /**
     *  Refactoring method to eliminate duplicate code in all find methods.
     *  This method converts a MongoDB Document to a DocumentModel by
     *  mapping the fields from the MongoDB Document to the DocumentModel.
     *  It is used by all find methods in the DocumentRepository class.
     *  @param document The MongoDB Document to be converted to a DocumentModel.
     *  @return The converted DocumentModel. If the document is null from the find methods
     *  this method also returns null. Otherwise, it returns the converted DocumentModel.
     *  Special handling is done for the lastModified field, which is converted from Date to Instant.
     */
    private DocumentModel mapDocument(Document document) {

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

        result.setChunksContentHash(
                document.getString("chunksContentHash")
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

}
