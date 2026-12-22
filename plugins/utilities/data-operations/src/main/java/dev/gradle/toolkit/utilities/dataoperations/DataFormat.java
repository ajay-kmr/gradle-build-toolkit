package dev.gradle.toolkit.utilities.dataoperations;

import dev.gradle.toolkit.jsonutils.Json;
import dev.gradle.toolkit.yamlutils.Yaml;
import org.gradle.api.GradleException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A data format, chosen by file extension.
 */
enum DataFormat {
    JSON {
        @Override
        Object parse(Path file) throws IOException {
            return Json.parse(file);
        }

        @Override
        void validate(Path file) throws IOException {
            Json.parse(file);
        }

        @Override
        String format(Object value) {
            return Json.format(value);
        }
    },
    YAML {
        @Override
        Object parse(Path file) throws IOException {
            return Yaml.parse(file);
        }

        @Override
        void validate(Path file) throws IOException {
            // Several documents in one file are valid, although they can be neither merged nor converted.
            Yaml.parseAll(Files.readString(file), file.toString());
        }

        @Override
        String format(Object value) {
            return Yaml.format(value);
        }
    };

    static DataFormat of(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".json")) {
            return JSON;
        }
        if (name.endsWith(".yaml") || name.endsWith(".yml")) {
            return YAML;
        }
        throw new GradleException(file + " has no known format. Use the extension .json, .yaml or .yml.");
    }

    /**
     * Finds YAML values that other tools read differently. The file must be well-formed.
     */
    static List<String> findBooleanWords(Path file) throws IOException {
        if (of(file) != YAML) {
            return List.of();
        }
        return Yaml.findBooleanWords(Files.readString(file), file.toString()).stream()
                .map(word -> word.describe() + " Set allowBooleanWords to accept it.").toList();
    }

    /**
     * Parses files in order, and fails for ambiguous YAML values in any of them unless they are allowed.
     */
    static List<Object> parseAll(List<Path> files, boolean allowBooleanWords) throws IOException {
        List<Object> values = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        for (Path file : files) {
            values.add(of(file).parse(file));
            if (!allowBooleanWords) {
                problems.addAll(findBooleanWords(file));
            }
        }
        if (!problems.isEmpty()) {
            throw new GradleException(String.join("\n", problems));
        }
        return values;
    }

    abstract Object parse(Path file) throws IOException;

    abstract void validate(Path file) throws IOException;

    abstract String format(Object value);
}
