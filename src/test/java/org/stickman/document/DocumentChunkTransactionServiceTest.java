package org.stickman.document;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class DocumentChunkTransactionServiceTest {

    @Test
    void shouldRejectNullDocument() {

        DocumentChunkTransactionService service =
                new DocumentChunkTransactionService(
                        null,
                        null,
                        null,
                        null
                );

        assertThrows(
                NullPointerException.class,
                () -> service.saveNewDocument(null)
        );
    }

}