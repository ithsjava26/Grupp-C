package org.stickman.document;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.stickman.chunking.ChunkRepository;
import org.stickman.model.ImportResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for file import validation,
 * supported formats and invalid paths.
 */
class FileImportServiceTest {

    private DocumentRepository documentRepository;
    private ChunkRepository chunkRepository;
    private DocumentChunkTransactionService transactionService;
    private FileImportService service;

    @BeforeEach
    void setUp() {

        documentRepository = mock(DocumentRepository.class);
        chunkRepository = mock(ChunkRepository.class);
        transactionService = mock(DocumentChunkTransactionService.class);

        service = new FileImportService(
                documentRepository,
                chunkRepository,
                transactionService
        );
    }

    @Test
    void shouldThrowExceptionWhenFileDoesNotExist(
            @TempDir Path tempDir) {

        Path missingFile = tempDir.resolve("missing-file.txt");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importFile(missingFile)
        );

        verifyNoInteractions(
                documentRepository,
                chunkRepository,
                transactionService
        );
    }

    @Test
    void shouldThrowExceptionForEmptyFile(
            @TempDir Path tempDir) throws IOException {

        Path emptyFile = tempDir.resolve("empty.txt");
        Files.createFile(emptyFile);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importFile(emptyFile)
        );

        verifyNoInteractions(
                documentRepository,
                chunkRepository,
                transactionService
        );
    }

    @Test
    void shouldRejectUnsupportedFileType(
            @TempDir Path tempDir) throws IOException {

        Path unsupportedFile = tempDir.resolve("image.jpg");

        Files.writeString(
                unsupportedFile,
                "Unsupported file content"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importFile(unsupportedFile)
        );

        verifyNoInteractions(
                documentRepository,
                chunkRepository,
                transactionService
        );
    }

    @Test
    void shouldSkipUnsupportedFiles(
            @TempDir Path tempDir) throws IOException {

        Files.writeString(
                tempDir.resolve("image.jpg"),
                "Unsupported content"
        );

        ImportResult result = service.importDirectory(tempDir);

        assertEquals(0, result.imported());
        assertEquals(0, result.updated());
        assertEquals(1, result.skipped());
        assertEquals(0, result.failed());

        assertTrue(result.errors().isEmpty());

        verifyNoInteractions(
                documentRepository,
                chunkRepository,
                transactionService
        );
    }

    @Test
    void shouldHandleEmptyDirectory(@TempDir Path tempDir) {

        ImportResult result = service.importDirectory(tempDir);

        assertEquals(0, result.imported());
        assertEquals(0, result.updated());
        assertEquals(0, result.skipped());
        assertEquals(0, result.failed());
        assertEquals(0, result.chunksCreated());

        assertTrue(result.errors().isEmpty());

        verifyNoInteractions(
                documentRepository,
                chunkRepository,
                transactionService
        );
    }

    @Test
    void shouldRejectInvalidDirectory(@TempDir Path tempDir) {

        Path invalidDirectory = tempDir.resolve("missing");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importDirectory(invalidDirectory)
        );

        verifyNoInteractions(
                documentRepository,
                chunkRepository,
                transactionService
        );
    }

    @Test
    void shouldRejectInvalidImportPath(@TempDir Path tempDir) {

        Path missingPath = tempDir.resolve("missing.txt");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importPath(missingPath)
        );

        verifyNoInteractions(
                documentRepository,
                chunkRepository,
                transactionService
        );
    }

    @Test
    void shouldRejectNullImportPath() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importPath(null)
        );

        verifyNoInteractions(
                documentRepository,
                chunkRepository,
                transactionService
        );
    }

}