package org.stickman.embedding;

import org.stickman.chunking.ChunkService;
import org.stickman.model.Chunk;

import java.util.ArrayList;
import java.util.List;

/**
 * Combines text chunking and embedding generation
 * to prepare documents for vector indexing.
 */
public class ChunkEmbeddingService {

    private final ChunkService chunkService;
    private final EmbeddingService embeddingService;

    public ChunkEmbeddingService(ChunkService chunkService, EmbeddingService embeddingService) {
        this.chunkService = chunkService;
        this.embeddingService = embeddingService;
    }

    /**
     * Generates embedded chunks for a document.
     * Returns a complete list or throws an exception if generation fails.
     */
    public List<Chunk> generateChunkEmbeddings(
            String documentId, String fileName, String content) {

        // validate input
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException("Document ID cannot be null or blank.");
        }
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("File name cannot be null or blank.");
        }
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Content cannot be null or blank.");
        }

        // Split content into text chunks
        List<String> textChunks = chunkService.chunkText(content);

        // Storage for completed chunks
        List<Chunk> chunks = new ArrayList<>();

        for (int i = 0; i < textChunks.size(); i++) {  // Process each chunk
            String chunkText = textChunks.get(i);    // Retrieve current chunk

            // Generate embedding for current chunk
            List<Double> embedding = embeddingService.generateEmbedding(chunkText);

            // Construct chunk with metadata and embedding
            Chunk chunk = new Chunk(
                    documentId,
                    fileName,
                    i,
                    chunkText,
                    embedding,
                    embeddingService.getModel()
            );
            chunks.add(chunk);          // add completed chunk to the list

        }
        return chunks;              // returns all completed chunks

    }
}
