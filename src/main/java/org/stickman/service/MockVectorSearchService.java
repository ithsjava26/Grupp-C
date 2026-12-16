package org.stickman.service;

import org.stickman.model.SearchResult;
import java.util.List;

/**
 * Temporary implementation of the vector search service.
 * Allows CLI development and testing before the actual
 * vector search service is integrated.
 */
public class MockVectorSearchService {

    /**
     * Simulates a vector search by returning a predefined result.
     * Does not perform embedding generation or similarity calculations.
     *
     * @param query the search query, currently unused
     * @return a list containing a predefined vector search result
     */
    public List<SearchResult> vectorSearch(String query) {
        return List.of(
                new SearchResult(
                        "doc2",
                        "programming.txt",
                        "Object-oriented programming uses classes and objects.",
                        0.87,
                        0
                )
        );
    }
}