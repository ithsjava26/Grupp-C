package org.stickman.cli;

import org.stickman.service.MockImportService;
import org.stickman.model.ImportResult;
import java.nio.file.Path;
import org.stickman.model.SearchResult;
import org.stickman.service.MockFullTextSearchService;
import org.stickman.service.MockVectorSearchService;
import java.util.List;
import java.nio.file.InvalidPathException;

public class Menu {

    private final MockImportService importService = new MockImportService();
    private final MockFullTextSearchService fullTextSearchService = new MockFullTextSearchService();
    private final MockVectorSearchService vectorSearchService = new MockVectorSearchService();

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
                case "5" -> IO.println("Search history");
                case "6" -> IO.println("Statistics");
                case "0" -> running = false;
                default -> IO.println("Invalid option.");
            }
        }
    }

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

    private void fullTextSearch() {
        String query = IO.readln("Enter search query: ");

        if (query.isBlank()) {
            IO.println("Search query cannot be empty.");
            return;
        }

        List<SearchResult> results = fullTextSearchService.fullTextSearch(query);
        showSearchResults(results);
    }

    private void vectorSearch() {
        String query = IO.readln("Enter search query: ");

        if (query.isBlank()) {
            IO.println("Search query cannot be empty.");
            return;
        }

        List<SearchResult> results = vectorSearchService.vectorSearch(query);
        showSearchResults(results);
    }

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

            if (result.chunkIndex() != null) {
                IO.println("Chunk: " + result.chunkIndex());
            }

            IO.println("--------------------");
        }
    }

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