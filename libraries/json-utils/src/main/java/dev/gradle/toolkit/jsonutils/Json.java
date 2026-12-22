package dev.gradle.toolkit.jsonutils;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.core.TokenStreamLocation;
import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * JSON as plain Java maps, lists, strings, numbers, booleans and nulls.
 */
public final class Json {
    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .enable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
            .build();

    private Json() {
    }

    /**
     * Parses a file.
     */
    public static Object parse(Path file) throws IOException {
        return parse(Files.readString(file), file.toString());
    }

    /**
     * Parses text.
     *
     * @param source a name for the text, used in errors
     * @throws JsonParseException if the text is empty, malformed or has duplicate keys
     */
    @SuppressWarnings("PMD.PreserveStackTrace") // The message has all details. Gradle would print the cause as well.
    public static Object parse(String text, String source) throws JsonParseException {
        if (text.isBlank()) {
            throw new JsonParseException(source, 1, 1, "the document is empty");
        }
        try {
            return MAPPER.readValue(text, Object.class);
        } catch (JacksonException e) {
            TokenStreamLocation at = e.getLocation();
            throw new JsonParseException(source, at == null ? 1 : at.getLineNr(), at == null ? 1 : at.getColumnNr(),
                    e.getOriginalMessage());
        }
    }

    /**
     * Formats a value with two-space indentation, {@code \n} line ends and a final newline. Map order is kept.
     */
    public static String format(Object value) {
        DefaultIndenter indenter = new DefaultIndenter("  ", "\n");
        DefaultPrettyPrinter printer = new DefaultPrettyPrinter()
                .withObjectIndenter(indenter).withArrayIndenter(indenter);
        try {
            return MAPPER.writer().with(printer).writeValueAsString(value) + "\n";
        } catch (JacksonException e) {
            throw new IllegalArgumentException("Value cannot be written as JSON: " + e.getOriginalMessage(), e);
        }
    }
}
