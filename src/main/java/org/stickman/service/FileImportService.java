package org.stickman.service;

import org.stickman.documents.DocumentModel;
import org.stickman.documents.DocumentRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

/**
 * Handles importing text files into MongoDB.
 * Validates files, reads their content and stores
 * documents using DocumentRepository.
 */
public class FileImportService {

    private final DocumentRepository repository;

    public FileImportService(DocumentRepository repository) {

        this.repository = repository;
    }

    /**
     * Imports a text or Markdown file into MongoDB.
     * @param path path to the file
     * @return ID of the imported document
     * @throws IOException if the file cannot be read
     * @throws IllegalArgumentException if the file is invalid
     */
    public String importFile(Path path) throws IOException {

        //Checks if file path exists
        if (!Files.exists(path)) {
            throw new IllegalArgumentException(
                    "File does not exist: " + path
            );
        }

        //Checks if file type is supported
        if (!isSupportedFile(path)) {
            throw new IllegalArgumentException(
                    "File type not supported: " + path
            );
        }

        String fileName =
                path.getFileName().toString();

        String content =
                Files.readString(path);

        //Checks if file is empty
        if (content.isBlank()) {
            throw new IllegalArgumentException(
                    "File is empty"
            );
        }

        Instant lastModified =
                Files.getLastModifiedTime(path)
                        .toInstant();

        DocumentModel document =
                new DocumentModel();

        document.setFileName(fileName);

        document.setFilePath(
                path.toAbsolutePath().toString());

        document.setContent(content);

        document.setHash(null);                     // TODO: Change hash from null, when HashUtil is implemented!

        document.setLastModified(
                lastModified);

        return repository.save(document);
    }

    /**
     * 'Help method', checks if the given file path is supported by the service.
     * @param path The file path to check.
     * @return True if the file is supported, false otherwise.
     */
    private boolean isSupportedFile(Path path) {

        String fileName =
                path.getFileName().toString()
                        .toLowerCase();

        return fileName.endsWith(".txt")
                || fileName.endsWith(".md");
    }

}