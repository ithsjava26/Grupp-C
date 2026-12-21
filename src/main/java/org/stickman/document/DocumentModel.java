package org.stickman.document;

import java.time.Instant;

/**
 * DocumentModel with all needed fields, constructor
 * and setters and getters.
 */

public class DocumentModel {

    private String id;

    private String fileName;

    private String filePath;

    private String content;

    private String hash;

    private String chunksContentHash;

    private Instant lastModified;

    public DocumentModel() {}

    public DocumentModel(String fileName,
                         String filePath,
                         String content,
                         String hash,
                         Instant lastModified) {

        this.fileName = fileName;
        this.filePath = filePath;
        this.content = content;
        this.hash = hash;
        this.lastModified = lastModified;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getHash() {
        return hash;
    }

    public void setHash(String hash) {
        this.hash = hash;
    }

    public Instant getLastModified() {
        return lastModified;
    }

    public void setLastModified(Instant lastModified) {
        this.lastModified = lastModified;
    }

    /**
     * Returns the content hash associated with stored chunks.
     *
     * @return hash of the chunk source content
     */
    public String getChunksContentHash() {
        return chunksContentHash;
    }

    /**
     * Sets the content hash associated with stored chunks.
     *
     * @param chunksContentHash hash of the chunk source content
     */
    public void setChunksContentHash(String chunksContentHash) {
        this.chunksContentHash = chunksContentHash;
    }

}
