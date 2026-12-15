package org.stickman.service;

import org.stickman.model.SearchResult;
import java.util.List;

public class MockFullTextSearchService {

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