package org.stickman.model;

import java.util.List;

/**
 * Represents the outcome of a file or directory import operation.
 * Contains document counts, created chunks and encountered errors.
 *
 * @param imported the number of newly imported documents
 * @param updated the number of existing documents successfully updated
 * @param skipped the number of documents skipped during import
 * @param failed the number of documents that failed to import
 * @param chunksCreated the total number of chunks created
 * @param errors the list of errors encountered during import
 */
public record ImportResult(
        int imported,
        int updated,
        int skipped,
        int failed,
        int chunksCreated,
        List<String> errors
) {}