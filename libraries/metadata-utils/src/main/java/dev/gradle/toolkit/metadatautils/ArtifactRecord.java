package dev.gradle.toolkit.metadatautils;

import dev.gradle.toolkit.fileutils.Checksums;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Describes one artifact file.
 *
 * @param name   the file name
 * @param size   the size in bytes
 * @param sha256 the lower-case hexadecimal SHA-256 digest
 */
public record ArtifactRecord(String name, long size, String sha256) {
    /**
     * Reads a file.
     */
    public static ArtifactRecord of(Path file) throws IOException {
        return new ArtifactRecord(file.getFileName().toString(), Files.size(file), Checksums.sha256(file));
    }

    /**
     * Reads files, sorted by path, skipping any that are not regular files.
     */
    public static List<ArtifactRecord> ofAll(Collection<Path> files) throws IOException {
        Map<String, ArtifactRecord> sorted = new TreeMap<>();
        for (Path file : files) {
            if (Files.isRegularFile(file)) {
                sorted.put(file.toString(), of(file));
            }
        }
        return List.copyOf(sorted.values());
    }

    /**
     * Returns an ordered map, for writing.
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("size", size);
        map.put("sha256", sha256);
        return map;
    }
}
