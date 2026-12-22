package org.stickman.search;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Indexes;
import org.bson.Document;
import com.mongodb.MongoException;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import org.stickman.model.SearchResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Performs full-text searches on stored MongoDB documents.
 */
public class FullTextSearchService {

    private final MongoCollection<Document> collection;

    /**
     * Initializes the service and creates a text index
     * on the document content field.
     *
     * @param database MongoDB database containing documents
     */
    public FullTextSearchService(MongoDatabase database) {

        Objects.requireNonNull(
                database,
                "Database cannot be null"
        );

        this.collection =
                database.getCollection("documents");

        collection.createIndex(
                Indexes.text("content")
        );
    }

    /**
     * Searches document content using MongoDB text search.
     *
     * @param query text to search for
     * @return matching documents ordered by relevance
     * @throws IllegalArgumentException if the query is invalid
     * @throws IllegalStateException if MongoDB search fails
     */
    public List<SearchResult> fullTextSearch(String query) {

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "Search query cannot be empty"
            );
        }

        try {
            List<SearchResult> results = new ArrayList<>();

            for (Document document : collection.find(
                    Filters.text(query)
            ).projection(
                    Projections.fields(
                            Projections.include(
                                    "fileName",
                                    "content"
                            ),
                            Projections.metaTextScore("score")
                    )
            ).sort(
                    Sorts.metaTextScore("score")
            )) {

                results.add(
                        new SearchResult(
                                document.getObjectId("_id").toHexString(),
                                document.getString("fileName"),
                                createSnippet(document.getString("content"), query),    //Add excerpt to result
                                document.getDouble("score"),
                                null
                        )
                );
            }

            return results;

        } catch (MongoException e) {
            throw new IllegalStateException(
                    "Failed to perform full-text search in MongoDB", e
            );
        }
    }

    /**
     * Creates a short text excerpt around a matching search term.
     *
     * @param content full document content
     * @param query search query
     * @return shortened text excerpt
     */
    private String createSnippet(String content, String query) {

        if (content == null || content.isBlank()) {
            return "";
        }

        final int maxLength = 200;

        if (content.length() <= maxLength) {
            return content;
        }

        String lowerContent = content.toLowerCase(Locale.ROOT);
        String lowerQuery = query.toLowerCase(Locale.ROOT).strip();

        // First, try to find the complete search phrase.
        int matchIndex = lowerContent.indexOf(lowerQuery);

        // If the phrase is absent, find the earliest matching search word.
        if (matchIndex < 0) {
            for (String word : lowerQuery.split("\\s+")) {

                if (word.isBlank()) {
                    continue;
                }

                int wordIndex = lowerContent.indexOf(word);

                if (wordIndex >= 0 &&
                        (matchIndex < 0 || wordIndex < matchIndex)) {
                    matchIndex = wordIndex;
                }
            }
        }

        int start = 0;

        if (matchIndex >= 0) {
            start = Math.max(0, matchIndex - maxLength / 2);
        }

        int end = Math.min(
                content.length(),
                start + maxLength
        );

        String snippet = content.substring(start, end);

        if (start > 0) {
            snippet = "..." + snippet;
        }

        if (end < content.length()) {
            snippet += "...";
        }

        return snippet;
    }

}
