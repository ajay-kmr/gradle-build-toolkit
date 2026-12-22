package dev.gradle.toolkit.yamlutils;

import org.snakeyaml.engine.v2.api.LoadSettings;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.core.TokenStreamLocation;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.dataformat.yaml.YAMLFactory;
import tools.jackson.dataformat.yaml.YAMLMapper;
import tools.jackson.dataformat.yaml.YAMLSchema;
import tools.jackson.dataformat.yaml.YAMLWriteFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * YAML as plain Java maps, lists, strings, numbers, booleans and nulls.
 *
 * <p>Follows YAML 1.2: only {@code true} and {@code false} are booleans, while {@code yes}, {@code no}, {@code on} and
 * {@code off} are text.
 */
public final class Yaml {
    private static final ObjectMapper MAPPER = YAMLMapper.builder(YAMLFactory.builder()
                    .yamlSchema(YAMLSchema.CORE)
                    .loadSettings(LoadSettings.builder().setSchema(new YamlScalars()).build())
                    .stringQuotingChecker(new YamlScalars.Quoting())
                    .build())
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            // What follows a document is the next one.
            .disable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
            .disable(YAMLWriteFeature.WRITE_DOC_START_MARKER)
            .enable(YAMLWriteFeature.MINIMIZE_QUOTES)
            .enable(YAMLWriteFeature.ALWAYS_QUOTE_NUMBERS_AS_STRINGS)
            .build();

    private Yaml() {
    }

    /**
     * Parses a file that holds one document.
     */
    public static Object parse(Path file) throws IOException {
        return parse(Files.readString(file), file.toString());
    }

    /**
     * Parses text that holds one document.
     *
     * @throws YamlParseException if it is malformed or does not hold exactly one document
     */
    public static Object parse(String text, String source) throws YamlParseException {
        List<Object> documents = parseAll(text, source);
        if (documents.size() != 1) {
            throw new YamlParseException(source, 1, 1, "expected one document but found " + documents.size());
        }
        return documents.get(0);
    }

    /**
     * Parses every document in a text.
     */
    @SuppressWarnings("PMD.PreserveStackTrace") // The message has all details. Gradle would print the cause as well.
    public static List<Object> parseAll(String text, String source) throws YamlParseException {
        // Not ObjectReader.readValues: it takes a list at the top level for a series of documents.
        try (JsonParser parser = MAPPER.createParser(text)) {
            List<Object> documents = new ArrayList<>();
            while (parser.nextToken() != null) {
                documents.add(MAPPER.readValue(parser, Object.class));
            }
            return documents;
        } catch (JacksonException e) {
            TokenStreamLocation at = e.getLocation();
            throw new YamlParseException(source, at == null ? 1 : at.getLineNr(), at == null ? 1 : at.getColumnNr(),
                    e.getOriginalMessage().lines().findFirst().orElse("malformed document"));
        }
    }

    /**
     * Finds every unquoted {@code yes}, {@code no}, {@code on} and {@code off} that is a value, not a key. The text must
     * be well-formed.
     */
    public static List<BooleanWord> findBooleanWords(String text, String source) {
        return BooleanWords.find(text, source);
    }

    /**
     * Formats one document. Map order is kept.
     */
    public static String format(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JacksonException e) {
            throw new IllegalArgumentException("Value cannot be written as YAML: " + e.getOriginalMessage(), e);
        }
    }
}
