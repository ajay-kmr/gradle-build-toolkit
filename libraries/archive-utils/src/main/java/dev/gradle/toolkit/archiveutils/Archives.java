package dev.gradle.toolkit.archiveutils;

import dev.gradle.toolkit.fileutils.SafePaths;
import dev.gradle.toolkit.fileutils.UnsafePathException;
import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.ArchiveInputStream;
import org.apache.commons.compress.archivers.ArchiveOutputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Creates, inspects and extracts archives. The format follows the file name.
 */
public final class Archives {
    /**
     * 1980-02-01T00:00:00Z, the fixed time Gradle also uses, since ZIP cannot hold earlier dates.
     */
    private static final long FIXED_TIME = 318_211_200_000L;

    private Archives() {
    }

    /**
     * Archives the files below a directory with sorted entries and fixed times, so equal input gives equal output.
     */
    public static void create(Path sourceDirectory, Path archive) throws IOException {
        ArchiveFormat format = ArchiveFormat.of(archive.getFileName().toString());
        List<Path> files;
        try (Stream<Path> walk = Files.walk(sourceDirectory)) {
            files = walk.filter(Files::isRegularFile).filter(f -> !f.toAbsolutePath().equals(archive.toAbsolutePath()))
                    .sorted().toList();
        }
        Files.createDirectories(archive.toAbsolutePath().getParent());
        try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(archive))) {
            if (format == ArchiveFormat.ZIP) {
                try (ZipArchiveOutputStream zip = new ZipArchiveOutputStream(out)) {
                    write(zip, sourceDirectory, files);
                }
            } else {
                try (TarArchiveOutputStream tar = new TarArchiveOutputStream(new GzipCompressorOutputStream(out))) {
                    tar.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);
                    tar.setBigNumberMode(TarArchiveOutputStream.BIGNUMBER_POSIX);
                    write(tar, sourceDirectory, files);
                }
            }
        }
    }

    /**
     * Lists entry names in archive order.
     */
    public static List<String> list(Path archive) throws IOException {
        List<String> names = new ArrayList<>();
        try (ArchiveInputStream<?> in = open(archive)) {
            for (ArchiveEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                names.add(entry.getName());
            }
        }
        return names;
    }

    /**
     * Extracts files and directories into a directory.
     *
     * @throws ArchiveException if an entry is a link, would leave the destination, or a limit is exceeded; every entry
     *                          name is checked before the first file is written
     */
    public static void extract(Path archive, Path destination, ArchiveLimits limits) throws IOException {
        long count = 0;
        try (ArchiveInputStream<?> in = open(archive)) {
            for (ArchiveEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                if (++count > limits.maxEntries()) {
                    throw new ArchiveException(archive + " exceeds the limit of " + limits.maxEntries() + " entries.");
                }
                target(archive, destination, entry);
            }
        }
        Files.createDirectories(destination);
        long remaining = limits.maxBytes();
        byte[] buffer = new byte[65536];
        try (ArchiveInputStream<?> in = open(archive)) {
            for (ArchiveEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                Path target = target(archive, destination, entry);
                if (target == null) {
                    continue;
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                    continue;
                }
                Files.createDirectories(target.getParent());
                try (OutputStream out = Files.newOutputStream(target)) {
                    for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
                        remaining -= n;
                        if (remaining < 0) {
                            throw new ArchiveException(
                                    archive + " exceeds the limit of " + limits.maxBytes() + " uncompressed bytes.");
                        }
                        out.write(buffer, 0, n);
                    }
                }
            }
        }
    }

    @SuppressWarnings("PMD.PreserveStackTrace") // The message has all details. Gradle would print the cause as well.
    private static Path target(Path archive, Path destination, ArchiveEntry entry) throws IOException {
        if (entry instanceof TarArchiveEntry tar && !tar.isFile() && !tar.isDirectory()
                || entry instanceof TarArchiveEntry link && (link.isSymbolicLink() || link.isLink())
                || entry instanceof ZipArchiveEntry zip && zip.isUnixSymlink()) {
            throw new ArchiveException(archive + " contains '" + entry.getName() + "', which is a link or special file.");
        }
        if (entry.isDirectory() && Path.of(entry.getName()).normalize().toString().isEmpty()) {
            return null;
        }
        try {
            return SafePaths.resolveInside(destination, entry.getName());
        } catch (UnsafePathException e) {
            throw new ArchiveException(archive + " contains '" + entry.getName() + "', which is outside the destination.");
        }
    }

    @SuppressWarnings("resource")
    private static ArchiveInputStream<?> open(Path archive) throws IOException {
        ArchiveFormat format = ArchiveFormat.of(archive.getFileName().toString());
        InputStream in = new BufferedInputStream(Files.newInputStream(archive));
        try {
            return format == ArchiveFormat.ZIP ? new ZipArchiveInputStream(in)
                    : new TarArchiveInputStream(
                    GzipCompressorInputStream.builder().setInputStream(in).setDecompressConcatenated(true).get());
        } catch (IOException e) {
            in.close();
            throw e;
        }
    }

    private static void write(ArchiveOutputStream<? extends ArchiveEntry> out, Path root, List<Path> files)
            throws IOException {
        for (Path file : files) {
            String name = root.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/");
            if (out instanceof ZipArchiveOutputStream zip) {
                ZipArchiveEntry entry = new ZipArchiveEntry(name);
                entry.setTime(FIXED_TIME);
                entry.setUnixMode(mode(file));
                zip.putArchiveEntry(entry);
            } else {
                TarArchiveEntry entry = new TarArchiveEntry(name);
                entry.setSize(Files.size(file));
                entry.setModTime(FIXED_TIME);
                entry.setMode(mode(file));
                ((TarArchiveOutputStream) out).putArchiveEntry(entry);
            }
            Files.copy(file, out);
            out.closeArchiveEntry();
        }
        out.finish();
    }

    private static int mode(Path file) {
        return Files.isExecutable(file) ? 0100755 : 0100644;
    }
}
