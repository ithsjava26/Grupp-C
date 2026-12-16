package org.stickman.cli;

import org.stickman.service.MockImportService;
import org.stickman.model.ImportResult;
import java.nio.file.Path;
import org.stickman.model.SearchResult;
import org.stickman.service.MockFullTextSearchService;
import org.stickman.service.MockVectorSearchService;
import java.util.List;
import java.nio.file.InvalidPathException;

/**
 * Manages the command-line interface of the application.
 * Handles user input, menu navigation, service calls
 * and presentation of import and search results.
 */
public class Menu {

    // Temporary services used until the actual implementations are integrated.
    private final MockImportService importService = new MockImportService();
    private final MockFullTextSearchService fullTextSearchService = new MockFullTextSearchService();
    private final MockVectorSearchService vectorSearchService = new MockVectorSearchService();

    /**
     * Runs the main menu loop and delegates user choices
     * to their corresponding methods until the user exits.
     */
    public void run() {
        boolean running = true;

        while (running) {
            showMenu();
            String choice = IO.readln();

            switch (choice) {
                case "1" -> importFile();
                case "2" -> importDirectory();
                case "3" -> fullTextSearch();
                case "4" -> vectorSearch();
                // Placeholders until history and statistics are integrated.
                case "5" -> IO.println("Search history");
                case "6" -> IO.println("Statistics");
                case "0" -> running = false;
                default -> IO.println("Invalid option.");
            }
        }
    }

    /**
     * Prompts the user for a file path, validates the input
     * and delegates the import to the import service.
     */
    private void importFile() {
        String path = IO.readln("Enter file path: ");

        if (path.isBlank()) {
            IO.println("File path cannot be empty.");
            return;
        }

        try {
            ImportResult result = importService.importPath(Path.of(path));
            showImportResult(result);
        } catch (InvalidPathException e) {
            IO.println("Invalid path.");
        }
    }

    /**
     * Displays a summary of the import operation,
     * including document counts, created chunks and errors.
     *
     * @param result the result returned by the import service
     */
    private void showImportResult(ImportResult result) {
        IO.println("\n=== IMPORT RESULT ===");
        IO.println("Imported: " + result.imported());
        IO.println("Updated: " + result.updated());
        IO.println("Skipped: " + result.skipped());
        IO.println("Failed: " + result.failed());
        IO.println("Chunks created: " + result.chunksCreated());

        for (String error : result.errors()) {
            IO.println("Error: " + error);
        }
    }

    /**
     * Prompts the user for a directory path, validates the input
     * and delegates the import to the import service.
     */
    private void importDirectory() {
        String path = IO.readln("Enter directory path: ");

        if (path.isBlank()) {
            IO.println("Directory path cannot be empty.");
            return;
        }

        try {
            ImportResult result = importService.importPath(Path.of(path));
            showImportResult(result);
        } catch (InvalidPathException e) {
            IO.println("Invalid path.");
        }
    }

    /**
     * Prompts the user for a search query and delegates
     * valid input to the full-text search service.
     */
    private void fullTextSearch() {
        String query = IO.readln("Enter search query: ");

        if (query.isBlank()) {
            IO.println("Search query cannot be empty.");
            return;
        }

        List<SearchResult> results = fullTextSearchService.fullTextSearch(query);
        showSearchResults(results);
    }

    /**
     * Prompts the user for a search query and delegates
     * valid input to the vector search service.
     */
    private void vectorSearch() {
        String query = IO.readln("Enter search query: ");

        if (query.isBlank()) {
            IO.println("Search query cannot be empty.");
            return;
        }

        List<SearchResult> results = vectorSearchService.vectorSearch(query);
        showSearchResults(results);
    }

    /**
     * Displays search results using a shared format
     * for both full-text and vector searches.
     *
     * @param results the list of results returned by the search service
     */
    private void showSearchResults(List<SearchResult> results) {
        if (results.isEmpty()) {
            IO.println("No results found.");
            return;
        }

        IO.println("\n=== SEARCH RESULTS ===");

        for (SearchResult result : results) {
            IO.println("Document ID: " + result.documentId());
            IO.println("File: " + result.fileName());
            IO.println("Text: " + result.text());
            IO.println("Score: " + result.score());

            // Display the chunk index only for chunk-based results.
            if (result.chunkIndex() != null) {
                IO.println("Chunk: " + result.chunkIndex());
            }

            IO.println("--------------------");
        }
    }

    /**
     * Displays the available menu options
     * and prompts the user to select an action.
     */
    public void showMenu() {
        System.out.println("\n=== STICKMAN ===");
        System.out.println("1. Import file");
        System.out.println("2. Import directory");
        System.out.println("3. Full-text search");
        System.out.println("4. Vector search");
        System.out.println("5. Search history");
        System.out.println("6. Statistics");
        System.out.println("0. Exit");
        System.out.print("Select an option: ");
    }
}