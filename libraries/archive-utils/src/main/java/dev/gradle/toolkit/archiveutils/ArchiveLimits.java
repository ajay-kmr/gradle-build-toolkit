package dev.gradle.toolkit.archiveutils;

/**
 * Limits that stop an archive from exhausting the disk.
 *
 * @param maxEntries the most entries to read
 * @param maxBytes   the most uncompressed bytes to read
 */
public record ArchiveLimits(long maxEntries, long maxBytes) {
    /**
     * 100,000 entries and 4 GiB.
     */
    public static final ArchiveLimits DEFAULT = new ArchiveLimits(100_000, 4L << 30);
}
