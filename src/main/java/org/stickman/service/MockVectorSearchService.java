package org.stickman.service;

import org.stickman.model.SearchResult;
import java.util.List;

public class MockVectorSearchService {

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