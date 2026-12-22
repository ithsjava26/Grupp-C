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
                                document.getString("content"),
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

}
