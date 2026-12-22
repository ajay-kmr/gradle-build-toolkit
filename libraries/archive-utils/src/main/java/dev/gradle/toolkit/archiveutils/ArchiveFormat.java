package dev.gradle.toolkit.archiveutils;

/**
 * A supported archive format.
 */
public enum ArchiveFormat {
    /**
     * ZIP.
     */
    ZIP,
    /**
     * TAR compressed with GZIP.
     */
    TAR_GZ;

    /**
     * Returns the format for a file name.
     *
     * @throws IllegalArgumentException if the extension is not supported
     */
    public static ArchiveFormat of(String fileName) {
        String name = fileName.toLowerCase(java.util.Locale.ROOT);
        if (name.endsWith(".tar.gz") || name.endsWith(".tgz")) {
            return TAR_GZ;
        }
        if (name.endsWith(".zip") || name.endsWith(".jar")) {
            return ZIP;
        }
        throw new IllegalArgumentException("Unsupported archive '" + fileName + "'. Use .zip, .jar, .tar.gz or .tgz.");
    }
}
