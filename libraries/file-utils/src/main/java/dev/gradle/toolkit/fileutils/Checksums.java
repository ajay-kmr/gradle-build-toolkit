package dev.gradle.toolkit.fileutils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * File digests.
 */
public final class Checksums {
    private Checksums() {
    }

    /**
     * Returns the lower-case hexadecimal SHA-256 digest of a file.
     */
    public static String sha256(Path file) throws IOException {
        return digest(file, "SHA-256");
    }

    /**
     * Returns the lower-case hexadecimal digest of a file.
     *
     * @throws IllegalArgumentException if the algorithm is unknown
     */
    public static String digest(Path file, String algorithm) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance(algorithm);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalArgumentException("Unknown digest algorithm '" + algorithm + "'. Use for example SHA-256.", e);
        }
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[65536];
            for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
                digest.update(buffer, 0, n);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }
}
