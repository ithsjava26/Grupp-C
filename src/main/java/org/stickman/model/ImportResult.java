package org.stickman.model;

import java.util.List;

public record ImportResult(
        int imported,
        int updated,
        int skipped,
        int failed,
        int chunksCreated,
        List<String> errors
) {}