package org.stickman.service;

import org.stickman.documents.DocumentModel;
import org.stickman.documents.DocumentRepository;
import org.stickman.model.ImportResult;
import org.stickman.util.HashUtil;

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

    private enum ImportStatus {
        IMPORTED,
        UPDATED,
        SKIPPED
    }

    private record FileImportOutcome(
            String documentId,
            ImportStatus status
    ) {
    }

    public FileImportService(DocumentRepository repository) {

        this.repository = repository;
    }

    /**
     * Imports a supported text file into MongoDB.
     * @param path path to the file
     * @return ID of the imported or existing document
     * @throws IOException if the file cannot be read
     * @throws IllegalArgumentException if the file is invalid
     */
    public String importFile(Path path) throws IOException {

        FileImportOutcome outcome = importFileInternal(path);

        return outcome.documentId();
    }

    /**
     * Imports a file and determines whether it is new,
     * updated or unchanged.
     * @param path path to the file
     * @return document ID and import status
     * @throws IOException if the file cannot be read
     * @throws IllegalArgumentException if the file is invalid
     */
    private FileImportOutcome importFileInternal(Path path) throws IOException {

        // Check that the path points to a valid file.
        if (path == null || !Files.isRegularFile(path)) {
            throw new IllegalArgumentException(
                    "Invalid file: " + path
            );
        }

        // Check that the file format is supported.
        String fileName = path.getFileName().toString();
        String lowerName = fileName.toLowerCase(Locale.ROOT);

        if (!lowerName.endsWith(".txt")
                && !lowerName.endsWith(".md")) {

            throw new IllegalArgumentException(
                    "Unsupported file type: " + fileName
            );
        }

        // Read the file content.
        String content = Files.readString(path);

        if (content.isBlank()) {
            throw new IllegalArgumentException(
                    "File is empty: " + fileName
            );
        }

        // Extract file metadata.
        String filePath = path.toAbsolutePath()
                .normalize()
                .toString();

        Instant lastModified = Files.getLastModifiedTime(path)
                .toInstant();

        // Calculate SHA-256 hash.
        String hash = HashUtil.sha256(content);

        // Check if the file already exists in MongoDB.
        DocumentModel existing = repository.findByFilePath(filePath);

        // CASE 1: The file exists and its content has not changed.
        if (existing != null && hash.equals(existing.getHash())) {

            return new FileImportOutcome(
                    existing.getId(),
                    ImportStatus.SKIPPED
            );
        }

        // CASE 2: The file exists but its content has changed.
        if (existing != null) {

            existing.setFileName(fileName);
            existing.setContent(content);
            existing.setHash(hash);
            existing.setLastModified(lastModified);

            boolean updated = repository.update(existing);

            if (!updated) {
                throw new IllegalStateException(
                        "Could not update document: " + filePath
                );
            }

            return new FileImportOutcome(
                    existing.getId(),
                    ImportStatus.UPDATED
            );
        }

        // CASE 3: The file has not been imported before.
        DocumentModel document = new DocumentModel(
                fileName,
                filePath,
                content,
                hash,
                lastModified
        );

        String documentId = repository.save(document);

        return new FileImportOutcome(
                documentId,
                ImportStatus.IMPORTED
        );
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
        int updated = 0;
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

                    FileImportOutcome outcome = importFileInternal(path);

                    switch (outcome.status()) {
                        case IMPORTED -> imported++;
                        case UPDATED -> updated++;
                        case SKIPPED -> skipped++;
                    }

                } catch (IOException | RuntimeException e) {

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
                updated,
                skipped,
                failed,
                0,          //TODO, when integrated with chunks (Laura)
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
            throw new IllegalArgumentException(
                    "Path cannot be null"
            );
        }

        if (Files.isDirectory(path)) {
            return importDirectory(path);
        }

        if (Files.isRegularFile(path)) {

            try {
                FileImportOutcome outcome = importFileInternal(path);

                int imported = 0;
                int updated = 0;
                int skipped = 0;

                switch (outcome.status()) {
                    case IMPORTED -> imported++;
                    case UPDATED -> updated++;
                    case SKIPPED -> skipped++;
                }

                return new ImportResult(
                        imported,
                        updated,
                        skipped,
                        0,
                        0,
                        List.of()
                );

            } catch (IOException | RuntimeException e) {

                return new ImportResult(
                        0,
                        0,
                        0,
                        1,
                        0,
                        List.of(
                                "Failed to import " + path
                                        + ": " + e.getMessage()
                        )
                );
            }
        }

        throw new IllegalArgumentException(
                "Invalid path: " + path
        );
    }

}