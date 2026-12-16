package org.stickman.chunking;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Splits document text into overlapping chunks using a sliding window.
 * Each chunk contains up to 250 words with a 30-word overlap to preserve
 * context across chunk boundaries.
 * Returns an ordered list of text chunks for embedding generation.
 */

public class ChunkService {

    private static final int CHUNK_SIZE = 250; // Words per chunk
    private static final int OVERLAP = 30;     // Shared words (12%)

    public List<String> chunkText(String text) {

        List<String> chunks = new ArrayList<>();

        // Reject null, empty or blank text
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text cannot be empty.");
        }

        // Remove surrounding whitespace and split into words
        String[] words = text.strip().split("\\s+");

        // Move 220 words per iteration, preserving 30 overlapping words
        int stepSize = CHUNK_SIZE - OVERLAP;

        // Slide through the document (start: 0, 220, 440...)
        for (int start = 0; start < words.length; start += stepSize) {

            // Calculate the exclusive end index
            int end = start + CHUNK_SIZE;

            // Adjust the final chunk to stay within array bounds
            if (end > words.length) {
                end = words.length;
            }

            // Copy words from start (inclusive) to end (exclusive)
            String[] chunkWords = Arrays.copyOfRange(words, start, end);

            // Join words into a string, separated by single spaces
            String chunk = String.join(" ", chunkWords);

            // Store the completed chunk
            chunks.add(chunk);

            // Stop at the final word to avoid redundant trailing chunks
            if (end == words.length) {
                break;
            }
        }

        // Return ordered chunks for embedding generation
        return chunks;
    }
}