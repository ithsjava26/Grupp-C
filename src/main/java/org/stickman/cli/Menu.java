package org.stickman.cli;

import org.stickman.model.ImportResult;
import org.stickman.model.SearchResponse;
import org.stickman.model.SearchResult;
import org.stickman.document.ImportCoordinator;
import com.mongodb.MongoException;
import java.io.UncheckedIOException;
import org.stickman.search.SearchCoordinator;
import org.stickman.tracking.SearchHistoryService;
import org.stickman.tracking.StatisticsService;
import redis.clients.jedis.exceptions.JedisException;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

/**
 * Manages the command-line interface of the application.
 * Handles user input, menu navigation, service calls
 * and presentation of import and search results.
 */
public class Menu {

    private final ImportCoordinator importCoordinator;

    private final SearchCoordinator searchCoordinator;
    private final StatisticsService statisticsService;
    private final SearchHistoryService searchHistoryService;

    /**
     * Initializes the menu with the required services.
     *
     * @param statisticsService the service used to retrieve search statistics
     * @param searchHistoryService the service used to manage search history
     * @param searchCoordinator the search coordinator
     * @param importCoordinator the import coordinator
     */
    public Menu(
            StatisticsService statisticsService,
            SearchHistoryService searchHistoryService,
            SearchCoordinator searchCoordinator,
            ImportCoordinator importCoordinator) {

        this.statisticsService = statisticsService;
        this.searchHistoryService = searchHistoryService;
        this.searchCoordinator = searchCoordinator;
        this.importCoordinator = importCoordinator;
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
     * Prompts the user for a file path and delegates the import.
     */
    private void importFile() {
        String path = IO.readln("Enter file path: ");

        if (path.isBlank()) {
            IO.println("File path cannot be empty.");
            return;
        }

        executeImport(path);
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
     * Prompts the user for a directory path and delegates the import.
     */
    private void importDirectory() {
        String path = IO.readln("Enter directory path: ");

        if (path.isBlank()) {
            IO.println("Directory path cannot be empty.");
            return;
        }

        executeImport(path);
    }

    /**
     * Prompts the user for a full-text search query
     * and delegates the search to the coordinator.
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
     * Prompts the user for a vector search query
     * and delegates the search to the coordinator.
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
     * Returns to the main menu if Redis retrieval fails.
     */
    private void showSearchHistory() {
        List<String> history;

        try {
            history = searchHistoryService.getHistory();
        } catch (JedisException e) {
            IO.println("Search history is currently unavailable.");
            return;
        }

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
     * Returns to the main menu if statistics retrieval fails.
     */
    private void showStatistics() {
        try {
            long total = statisticsService.getTotal();
            long hits = statisticsService.getHits();
            long misses = statisticsService.getMisses();
            double hitRate = statisticsService.getHitRate();

            IO.println("\n=== STATISTICS ===");
            IO.println("Total searches: " + total);
            IO.println("Cache hits: " + hits);
            IO.println("Cache misses: " + misses);
            IO.println(String.format("Cache hit rate: %.2f%%", hitRate));

        } catch (JedisException | NumberFormatException e) {
            IO.println("Search statistics are currently unavailable.");
        }
    }

    /**
     * Executes a search through the coordinator and displays
     * the execution time, cache status and search results.
     *
     * @param searchType the type of search
     * @param query the search query
     */
    private void executeSearch(String searchType, String query) {
        try {
            IO.println("\n[STICKMAN] Searching documents...");

            long startTime = System.nanoTime();

            SearchResponse response = searchCoordinator.search(searchType, query);

            double elapsedTime =
                    (System.nanoTime() - startTime) / 1_000_000.0;

            IO.println(String.format(
                    "[STICKMAN] Search completed in %.2f ms.",
                    elapsedTime
            ));

            IO.println(response.cacheHit()
                    ? "Cache hit."
                    : "Results retrieved without cache.");

            showSearchResults(response.results());

        } catch (IllegalArgumentException e) {
            IO.println("Invalid search: " + e.getMessage());
        } catch (IllegalStateException | JedisException | MongoException e) {
            IO.println("Search failed: " + e.getMessage());
        }
    }

    /**
     * Executes an import through the coordinator and displays
     * the execution time and import result.
     * Handles import failures without terminating the CLI.
     *
     * @param path the file or directory path
     */
    private void executeImport(String path) {
        try {
            IO.println("\n[STICKMAN] Importing documents...");

            long startTime = System.nanoTime();

            ImportResult result =
                    importCoordinator.importPath(Path.of(path));

            double elapsedTime =
                    (System.nanoTime() - startTime) / 1_000_000.0;

            IO.println(String.format(
                    "[STICKMAN] Import completed in %.2f ms.",
                    elapsedTime
            ));

            showImportResult(result);

        } catch (InvalidPathException e) {
            IO.println("Invalid path.");
        } catch (IllegalArgumentException e) {
            IO.println("Invalid import: " + e.getMessage());
        } catch (IllegalStateException | MongoException |
                 UncheckedIOException e) {
            IO.println("Import failed: " + e.getMessage());
        }
    }

    /**
     * Displays the main menu with the official Stickman mascot
     * and prompts the user to select an action.
     */
    public void showMenu() {
        IO.println("");
        IO.println("+------------------------------------------------+");
        IO.println("|     .-\"\"\"\"-.     S T I C K M A N               |");
        IO.println("|    /  o  o  \\    Document Search Engine        |");
        IO.println("|   |    ^     |                                 |");
        IO.println("|   |  \\___/   |   [1] Import file               |");
        IO.println("|    \\________/    [2] Import directory          |");
        IO.println("|      /| |\\                                     |");
        IO.println("|     / | | \\      [3] Full-text search          |");
        IO.println("|       / \\        [4] Vector search             |");
        IO.println("|      /   \\                                     |");
        IO.println("|                  [5] Search history            |");
        IO.println("|                  [6] Statistics     [0] Exit   |");
        IO.println("+------------------------------------------------+");
        IO.print("Select an option: ");
    }
}