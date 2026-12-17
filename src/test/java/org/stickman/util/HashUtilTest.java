package org.stickman.util;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/**
 * Tests SHA-256 hashing, including hash consistency,
 * different content and expected hash length.
 */
class HashUtilTest {

    @Test
    void shouldGenerateSameHashForSameContent() {

        String first = HashUtil.sha256("Hello MongoDB");
        String second = HashUtil.sha256("Hello MongoDB");

        assertEquals(first, second);
    }

    @Test
    void shouldGenerateDifferentHashesForDifferentContent() {

        String first = HashUtil.sha256("Hello MongoDB");
        String second = HashUtil.sha256("Hello Redis");

        assertNotEquals(first, second);
    }

    @Test
    void shouldGenerate64CharacterHash() {

        String hash = HashUtil.sha256("Test");

        assertEquals(64, hash.length());
    }

}