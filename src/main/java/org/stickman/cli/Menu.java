package org.stickman.cli;

import org.stickman.model.ImportResult;
import org.stickman.model.SearchResponse;
import org.stickman.model.SearchResult;
import org.stickman.service.MockImportService;
import org.stickman.service.SearchCoordinator;
import org.stickman.service.SearchHistoryService;
import org.stickman.service.StatisticsService;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

/**
 * Manages the command-line interface of the application.
 * Handles user input, menu navigation, service calls
 * and presentation of import and search results.
 */
public class Menu {

    // Temporary services used until the actual implementations are integrated.
    private final MockImportService importService = new MockImportService();
    private final SearchCoordinator searchCoordinator;

    private final StatisticsService statisticsService;
    private final SearchHistoryService searchHistoryService;

    /**
     * Initializes the menu with statistics and search history services.
     *
     * @param statisticsService the service used to retrieve search statistics
     * @param searchHistoryService the service used to manage search history
     * @param searchCoordinator the search coordinator
     */
    public Menu(
            StatisticsService statisticsService,
            SearchHistoryService searchHistoryService,
            SearchCoordinator searchCoordinator) {

        this.statisticsService = statisticsService;
        this.searchHistoryService = searchHistoryService;
        this.searchCoordinator = searchCoordinator;
    }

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
                case "5" -> showSearchHistory();
                case "6" -> showStatistics();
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

        executeSearch("fulltext", query);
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

        executeSearch("vector", query);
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
     * Displays the most recent searches retrieved from Redis.
     * Separates the search type from the original query.
     */
    private void showSearchHistory() {
        List<String> history = searchHistoryService.getHistory();

        IO.println("\n=== SEARCH HISTORY ===");

        if (history.isEmpty()) {
            IO.println("No search history found.");
            return;
        }

        for (int i = 0; i < history.size(); i++) {
            String[] entry = history.get(i).split(":", 2);

            IO.println((i + 1) + ". [" + entry[0] + "] " + entry[1]);
        }
        String choice = IO.readln("Select a search or 0 to return: ");

        try {
            int index = Integer.parseInt(choice);

            if (index == 0) {
                return;
            }

            if (index < 1 || index > history.size()) {
                IO.println("Invalid selection.");
                return;
            }

            String[] entry = history.get(index - 1).split(":", 2);
            executeSearch(entry[0], entry[1]);

        } catch (NumberFormatException e) {
            IO.println("Invalid selection.");
        }
    }

    /**
     * Displays persistent search statistics retrieved from Redis.
     */
    private void showStatistics() {
        IO.println("\n=== STATISTICS ===");
        IO.println("Total searches: " + statisticsService.getTotal());
        IO.println("Cache hits: " + statisticsService.getHits());
        IO.println("Cache misses: " + statisticsService.getMisses());
        IO.println(String.format("Cache hit rate: %.2f%%",
                statisticsService.getHitRate()));
    }

    /**
     * Executes a search based on its type and query.
     *
     * @param searchType the type of search to execute
     * @param query the search query
     */
    /**
     * Executes a search through the coordinator and displays
     * the results and cache status.
     *
     * @param searchType the type of search
     * @param query the search query
     */
    private void executeSearch(String searchType, String query) {
        try {
            SearchResponse response = searchCoordinator.search(searchType, query);

            IO.println(response.cacheHit() ? "Cache hit." : "Cache miss.");

            showSearchResults(response.results());

        } catch (IllegalArgumentException e) {
            IO.println("Invalid search: " + e.getMessage());
        } catch (IllegalStateException e) {
            IO.println("Search failed: " + e.getMessage());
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