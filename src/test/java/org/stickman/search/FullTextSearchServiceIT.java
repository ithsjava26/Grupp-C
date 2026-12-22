package org.stickman.search;

import com.mongodb.client.MongoDatabase;
import org.junit.jupiter.api.Test;
import org.stickman.connection.MongoConnection;
import org.stickman.document.DocumentModel;
import org.stickman.document.DocumentRepository;
import org.stickman.model.SearchResult;
import org.stickman.util.HashUtil;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for MongoDB full-text search,
 * including relevance scoring and text snippets.
 */
class FullTextSearchServiceIT {

    /**
     * Verifies that full-text search finds a document
     * containing the requested search term.
     */
    @Test
    void shouldFindDocumentBySearchTerm() {

        try (MongoConnection connection = new MongoConnection()) {

            String databaseName =
                    "fulltext_test_" +
                            UUID.randomUUID().toString()
                                    .replace("-", "");

            MongoDatabase database =
                    connection.getClient().getDatabase(databaseName);

            try {
                DocumentRepository repository =
                        new DocumentRepository(database);

                FullTextSearchService service =
                        new FullTextSearchService(database);

                String content =
                        "MongoDB supports full text search using indexes.";

                DocumentModel document = new DocumentModel(
                        "search-test.txt",
                        "search-test-" + UUID.randomUUID() + ".txt",
                        content,
                        HashUtil.sha256(content),
                        Instant.now()
                );

                String documentId = repository.save(document);

                List<SearchResult> results =
                        service.fullTextSearch("MongoDB");

                assertEquals(1, results.size());

                SearchResult result = results.getFirst();

                assertEquals(documentId, result.documentId());
                assertEquals("search-test.txt", result.fileName());
                assertEquals(content, result.text());
                assertNull(result.chunkIndex());
                assertTrue(result.score() > 0);

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that a search without matching documents
     * returns an empty result list.
     */
    @Test
    void shouldReturnEmptyListWhenNoDocumentsMatch() {

        try (MongoConnection connection = new MongoConnection()) {

            String databaseName =
                    "fulltext_test_" +
                            UUID.randomUUID().toString()
                                    .replace("-", "");

            MongoDatabase database =
                    connection.getClient().getDatabase(databaseName);

            try {
                FullTextSearchService service =
                        new FullTextSearchService(database);

                List<SearchResult> results =
                        service.fullTextSearch("nonexistenttermxyz");

                assertNotNull(results);
                assertTrue(results.isEmpty());

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that multiple matching documents are returned
     * in descending relevance order.
     */
    @Test
    void shouldReturnMultipleResultsOrderedByRelevance() {

        try (MongoConnection connection = new MongoConnection()) {

            String databaseName =
                    "fulltext_test_" +
                            UUID.randomUUID().toString()
                                    .replace("-", "");

            MongoDatabase database =
                    connection.getClient().getDatabase(databaseName);

            try {
                DocumentRepository repository =
                        new DocumentRepository(database);

                FullTextSearchService service =
                        new FullTextSearchService(database);

                String firstContent =
                        "MongoDB MongoDB MongoDB supports document storage.";

                String secondContent =
                        "MongoDB is a NoSQL database.";

                String unrelatedContent =
                        "Redis provides caching and key-value storage.";

                DocumentModel firstDocument = new DocumentModel(
                        "first.txt",
                        "first-" + UUID.randomUUID() + ".txt",
                        firstContent,
                        HashUtil.sha256(firstContent),
                        Instant.now()
                );

                DocumentModel secondDocument = new DocumentModel(
                        "second.txt",
                        "second-" + UUID.randomUUID() + ".txt",
                        secondContent,
                        HashUtil.sha256(secondContent),
                        Instant.now()
                );

                DocumentModel unrelatedDocument = new DocumentModel(
                        "redis.txt",
                        "redis-" + UUID.randomUUID() + ".txt",
                        unrelatedContent,
                        HashUtil.sha256(unrelatedContent),
                        Instant.now()
                );

                repository.save(firstDocument);
                repository.save(secondDocument);
                repository.save(unrelatedDocument);

                List<SearchResult> results =
                        service.fullTextSearch("MongoDB");

                assertEquals(2, results.size());

                // Verify that only matching documents are returned.
                assertTrue(results.stream().anyMatch(
                        result -> result.fileName().equals("first.txt")
                ));

                assertTrue(results.stream().anyMatch(
                        result -> result.fileName().equals("second.txt")
                ));

                assertTrue(results.stream().noneMatch(
                        result -> result.fileName().equals("redis.txt")
                ));

                // Verify descending relevance order.
                assertTrue(
                        results.get(0).score() >= results.get(1).score()
                );

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that null, empty and blank search queries
     * are rejected before executing a MongoDB search.
     */
    @Test
    void shouldRejectInvalidSearchQueries() {

        try (MongoConnection connection = new MongoConnection()) {

            String databaseName =
                    "fulltext_test_" +
                            UUID.randomUUID().toString()
                                    .replace("-", "");

            MongoDatabase database =
                    connection.getClient().getDatabase(databaseName);

            try {
                FullTextSearchService service =
                        new FullTextSearchService(database);

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.fullTextSearch(null)
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.fullTextSearch("")
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.fullTextSearch("   ")
                );

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that MongoDB full-text search
     * can find documents containing Swedish text.
     */
    @Test
    void shouldFindDocumentContainingSwedishText() {

        try (MongoConnection connection = new MongoConnection()) {

            String databaseName =
                    "fulltext_test_" +
                            UUID.randomUUID().toString()
                                    .replace("-", "");

            MongoDatabase database =
                    connection.getClient().getDatabase(databaseName);

            try {
                DocumentRepository repository =
                        new DocumentRepository(database);

                FullTextSearchService service =
                        new FullTextSearchService(database);

                String content =
                        "MongoDB används för att lagra dokument och sökdata.";

                DocumentModel document = new DocumentModel(
                        "svensk-guide.txt",
                        "svensk-guide-" + UUID.randomUUID() + ".txt",
                        content,
                        HashUtil.sha256(content),
                        Instant.now()
                );

                String documentId = repository.save(document);

                List<SearchResult> results =
                        service.fullTextSearch("sökdata");

                assertEquals(1, results.size());
                assertEquals(
                        documentId,
                        results.getFirst().documentId()
                );

                assertEquals(
                        "svensk-guide.txt",
                        results.getFirst().fileName()
                );

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that full-text search returns a short excerpt
     * containing a matching term from a long document.
     */
    @Test
    void shouldReturnSnippetAroundSearchTerm() {

        try (MongoConnection connection = new MongoConnection()) {

            String databaseName =
                    "fulltext_test_" +
                            UUID.randomUUID().toString().replace("-", "");

            MongoDatabase database =
                    connection.getClient().getDatabase(databaseName);

            try {
                DocumentRepository repository =
                        new DocumentRepository(database);

                FullTextSearchService service =
                        new FullTextSearchService(database);

                // Place the search term far into the document.
                String content =
                        "This document contains introductory information. "
                                .repeat(20)
                                + "MongoDB provides document storage and text search. "
                                + "Additional information follows. ".repeat(20);

                DocumentModel document = new DocumentModel(
                        "long-document.txt",
                        "long-document-" + UUID.randomUUID() + ".txt",
                        content,
                        HashUtil.sha256(content),
                        Instant.now()
                );

                String documentId = repository.save(document);

                List<SearchResult> results =
                        service.fullTextSearch("MongoDB");

                assertEquals(1, results.size());

                SearchResult result = results.getFirst();

                assertEquals(documentId, result.documentId());

                // Verify that the excerpt contains the search term.
                assertTrue(
                        result.text().contains("MongoDB")
                );

                // Verify that the excerpt is shorter than the document.
                assertTrue(
                        result.text().length() < content.length()
                );

                // Verify that the excerpt is reasonably short.
                assertTrue(
                        result.text().length() <= 206
                );

            } finally {
                database.drop();
            }
        }
    }

    /**
     * Verifies that snippets contain a matching word
     * when search terms are separated in the document.
     */
    @Test
    void shouldCreateSnippetForMultipleSearchTerms() {

        try (MongoConnection connection = new MongoConnection()) {

            String databaseName =
                    "fulltext_test_" +
                            UUID.randomUUID().toString().replace("-", "");

            MongoDatabase database =
                    connection.getClient().getDatabase(databaseName);

            try {
                DocumentRepository repository =
                        new DocumentRepository(database);

                FullTextSearchService service =
                        new FullTextSearchService(database);

                String content =
                        "This is introductory text. ".repeat(20)
                                + "MongoDB supports reliable transactions across collections. "
                                + "Additional documentation follows. ".repeat(20);

                DocumentModel document = new DocumentModel(
                        "multiple-terms.txt",
                        "multiple-terms-" + UUID.randomUUID() + ".txt",
                        content,
                        HashUtil.sha256(content),
                        Instant.now()
                );

                String documentId = repository.save(document);

                List<SearchResult> results =
                        service.fullTextSearch("MongoDB transactions");

                assertEquals(1, results.size());

                SearchResult result = results.getFirst();

                assertEquals(documentId, result.documentId());

                assertTrue(
                        result.text().contains("MongoDB")
                );

                assertTrue(
                        result.text().length() <= 206
                );

                assertTrue(
                        result.text().length() < content.length()
                );

            } finally {
                database.drop();
            }
        }
    }

}