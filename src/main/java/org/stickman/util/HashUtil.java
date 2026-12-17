package org.stickman.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Calculates the SHA-256 hash of a text.
 */
public final class HashUtil {

    private HashUtil() {}

    /**
     * Calculates the SHA-256 hash of a text.
     * @param content text to hash
     * @return SHA-256 hash as a hexadecimal string
     */
    public static String sha256(String content) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    content.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 is not available", e
            );
        }
    }

}
