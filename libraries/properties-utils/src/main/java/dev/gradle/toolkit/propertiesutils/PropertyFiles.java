package dev.gradle.toolkit.propertiesutils;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Java properties files in UTF-8.
 */
public final class PropertyFiles {
    private PropertyFiles() {
    }

    /**
     * Loads a file, sorted by key.
     */
    public static Map<String, String> load(Path file) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) {
            properties.load(reader);
        } catch (IllegalArgumentException e) {
            throw new IOException("Malformed properties file " + file + ": " + e.getMessage(), e);
        }
        Map<String, String> result = new TreeMap<>();
        properties.forEach((key, value) -> result.put((String) key, (String) value));
        return result;
    }

    /**
     * Formats entries sorted by key, without the timestamp that {@link Properties} adds.
     */
    public static String format(Map<String, String> values) {
        Properties properties = new Properties();
        properties.putAll(values);
        StringWriter writer = new StringWriter();
        try {
            properties.store(writer, null);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return writer.toString().lines().filter(line -> !line.startsWith("#")).sorted()
                .map(line -> line + "\n").collect(Collectors.joining());
    }
}
