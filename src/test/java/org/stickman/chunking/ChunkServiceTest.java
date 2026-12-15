package org.stickman.chunking;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.StringJoiner;

import static org.junit.jupiter.api.Assertions.*;

class ChunkServiceTest {

    private final ChunkService service = new ChunkService();

    // INPUT VALIDATION

    @Test
    void shouldRejectNullInput() {
        // Null input must be rejected before processing
        assertThrows(IllegalArgumentException.class,
                () -> service.chunkText(null));
    }

    @Test
    void shouldRejectEmptyInput() {
        // An empty string cannot produce a valid chunk
        assertThrows(IllegalArgumentException.class,
                () -> service.chunkText(""));
    }

    @Test
    void shouldRejectWhitespaceInput() {
        // Spaces, tabs and newlines alone are not valid content
        assertThrows(IllegalArgumentException.class,
                () -> service.chunkText("  \t\n  "));
    }


    // CHUNK SIZE AND BOUNDARIES

    @Test
    void shouldReturnSingleChunkForShortText() {
        // Text shorter than the chunk size should remain intact
        String text = "The stickman has escaped from prison again.";

        List<String> chunks = service.chunkText(text);

        assertEquals(1, chunks.size());
        assertEquals(text, chunks.getFirst());
    }

    @Test
    void shouldReturnSingleChunkForExactChunkSize() {
        // Exactly 250 words should produce one complete chunk
        String text = generateText(250);

        List<String> chunks = service.chunkText(text);

        assertEquals(1, chunks.size());
        assertEquals(250, countWords(chunks.getFirst()));
        assertEquals(text, chunks.getFirst());
    }

    @Test
    void shouldCreateMultipleChunksForLongText() {
        // A 600-word document should produce three overlapping chunks
        List<String> chunks = service.chunkText(generateText(600));

        assertEquals(3, chunks.size());
        assertEquals(250, countWords(chunks.get(0)));
        assertEquals(250, countWords(chunks.get(1)));
        assertEquals(160, countWords(chunks.get(2)));
    }

    @Test
    void shouldIncludeRemainingWordsInFinalChunk() {
        // The final chunk must include both overlap and remaining words
        List<String> chunks = service.chunkText(generateText(251));

        assertEquals(2, chunks.size());
        assertEquals(31, countWords(chunks.getLast()));
        assertTrue(chunks.getLast().endsWith("word251"));
    }

    @Test
    void shouldNotCreateRedundantTrailingChunk() {
        // All 240 words fit in one chunk, so no additional chunk is needed
        List<String> chunks = service.chunkText(generateText(240));

        assertEquals(1, chunks.size());
        assertEquals(240, countWords(chunks.getFirst()));
    }

    @Test
    void shouldStopAtExactFinalChunkBoundary() {
        // The second chunk reaches the end exactly
        List<String> chunks = service.chunkText(generateText(470));

        assertEquals(2, chunks.size());
        assertEquals(250, countWords(chunks.get(0)));
        assertEquals(250, countWords(chunks.get(1)));
    }


    // OVERLAP AND WORD ORDER

    @Test
    void shouldPreserveCorrectOverlap() {
        List<String> chunks = service.chunkText(generateText(600));

        // Verify that every pair of consecutive chunks shares 30 words
        for (int i = 0; i < chunks.size() - 1; i++) {

            String[] currentWords = chunks.get(i).split(" ");
            String[] nextWords = chunks.get(i + 1).split(" ");

            for (int j = 0; j < 30; j++) {
                assertEquals(
                        currentWords[currentWords.length - 30 + j],
                        nextWords[j]
                );
            }
        }
    }

    @Test
    void shouldPreserveWordOrderAndContent() {
        // Reconstruct the document by removing overlapping words
        String originalText = generateText(600);
        List<String> chunks = service.chunkText(originalText);

        StringBuilder reconstructed = new StringBuilder(chunks.getFirst());

        for (int i = 1; i < chunks.size(); i++) {

            String[] words = chunks.get(i).split(" ");

            // Skip the first 30 words because they are already included
            for (int j = 30; j < words.length; j++) {
                reconstructed.append(" ").append(words[j]);
            }
        }

        // Verify that no words were lost, duplicated or reordered
        assertEquals(originalText, reconstructed.toString());
    }

    // TEXT PROCESSING

    @Test
    void shouldNormalizeWhitespace() {
        // Multiple spaces, tabs and newlines should become single spaces
        String text = "  The stickman\t has\nescaped.  ";

        List<String> chunks = service.chunkText(text);

        assertEquals(1, chunks.size());
        assertEquals("The stickman has escaped.", chunks.getFirst());
    }


    // HELPER METHODS

    // Generate a document containing uniquely numbered words
    private String generateText(int wordCount) {
        StringJoiner joiner = new StringJoiner(" ");

        for (int i = 1; i <= wordCount; i++) {
            joiner.add("word" + i);
        }

        return joiner.toString();
    }

    // Count the number of words in a generated chunk
    private int countWords(String text) {
        return text.split("\\s+").length;
    }
}