package org.stickman.service;

import org.stickman.model.SearchResult;
import java.util.List;

/**
 * Temporary implementation of the full-text search service.
 * Allows CLI development and testing before the actual
 * full-text search service is integrated.
 */
public class MockFullTextSearchService {

    /**
     * Simulates a full-text search by returning a predefined result.
     * Does not perform any actual search or database operations.
     *
     * @param query the search query, currently unused
     * @return a list containing a predefined full-text search result
     */
    public List<SearchResult> fullTextSearch(String query) {
        return List.of(
                new SearchResult(
                        "doc1",
                        "java.txt",
                        "Java is an object-oriented programming language.",
                        2.5,
                        null
                )
        );
    }
}