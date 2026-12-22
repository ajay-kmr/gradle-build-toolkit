package dev.gradle.toolkit.fileutils;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Replacement of <code>{@literal @name@}</code>-style tokens with any pair of delimiters.
 */
public final class Tokens {
    private Tokens() {
    }

    /**
     * Replaces every token.
     *
     * @throws IllegalArgumentException naming every token that has no value
     */
    public static String replace(String text, Map<String, String> values, String begin, String end) {
        Pattern pattern = Pattern.compile(Pattern.quote(begin) + "\\s*([A-Za-z0-9_.-]+)\\s*" + Pattern.quote(end));
        Set<String> unknown = new TreeSet<>();
        StringBuilder result = new StringBuilder();
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            String value = values.get(matcher.group(1));
            if (value == null) {
                unknown.add(matcher.group(1));
                value = "";
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException("No value for placeholders: " + String.join(", ", unknown));
        }
        return matcher.appendTail(result).toString();
    }
}
