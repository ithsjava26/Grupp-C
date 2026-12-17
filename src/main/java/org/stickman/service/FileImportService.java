package org.stickman.service;

import org.stickman.documents.DocumentModel;
import org.stickman.documents.DocumentRepository;
import org.stickman.model.ImportResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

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

    /**
     * Imports supported text files from a directory.
     * @param directory path to the directory
     * @return summary of imported, skipped and failed files
     * @throws IllegalArgumentException if the directory is invalid
     * @throws UncheckedIOException if the directory cannot be read
     */
    public ImportResult importDirectory(Path directory) {

        //Control the directory
        if (directory == null || !Files.isDirectory(directory)) {
            throw new IllegalArgumentException(
                    "Invalid directory: " + directory
            );
        }

        int imported = 0;
        int skipped = 0;
        int failed = 0;

        List<String> errors = new ArrayList<>();

        //Read the directory
        try (Stream<Path> files = Files.list(directory)) {

            for (Path path : files.sorted().toList()) {

                if (!Files.isRegularFile(path)) {
                    skipped++;
                    continue;
                }

                String fileName = path.getFileName()
                        .toString()
                        .toLowerCase(Locale.ROOT);

                if (!fileName.endsWith(".txt")
                        && !fileName.endsWith(".md")) {
                    skipped++;
                    continue;
                }

                try {
                    importFile(path);
                    imported++;

                } catch (IOException | IllegalArgumentException e) {
                    failed++;

                    errors.add(
                            "Failed to import " + path + ": "
                                    + e.getMessage()
                    );
                }
            }

        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Could not read directory: " + directory, e
            );
        }

        return new ImportResult(
                imported,
                0,          // updated
                skipped,
                failed,
                0,          // chunksCreated
                List.copyOf(errors)
        );
    }

    /**
     * Imports a file or directory from the given path.
     * @param path path to a file or directory
     * @return summary of the import operation
     * @throws IllegalArgumentException if the path is invalid
     */
    public ImportResult importPath(Path path) {

        if (path == null) {
            throw new IllegalArgumentException("Path cannot be null");
        }

        if (Files.isDirectory(path)) {
            return importDirectory(path);
        }

        if (Files.isRegularFile(path)) {

            try {
                importFile(path);

                return new ImportResult(
                        1, 0, 0, 0, 0, List.of()
                );

            } catch (IOException | IllegalArgumentException e) {

                return new ImportResult(
                        0, 0, 0, 1, 0,
                        List.of(e.getMessage())
                );
            }
        }

        throw new IllegalArgumentException(
                "Invalid path: " + path
        );
    }

}