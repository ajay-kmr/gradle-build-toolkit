package dev.gradle.toolkit.propertiesutils;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Selects and masks entries by key pattern, where {@code *} matches any characters. Case is ignored.
 */
public final class PropertySelector {
    /**
     * The value written in place of a masked one.
     */
    public static final String MASK = "********";

    /**
     * Key patterns that usually hold credentials.
     */
    public static final List<String> SENSITIVE_KEYS =
            List.of("*password*", "*passwd*", "*secret*", "*token*", "*credential*", "*apikey*", "*api-key*",
                    "*api.key*", "*api_key*", "*privatekey*", "*private-key*", "*private.key*", "*private_key*");

    private PropertySelector() {
    }

    /**
     * Returns entries matching any include (all, if there are none) and no exclude.
     */
    public static Map<String, String> select(
            Map<String, String> values, Collection<String> includes, Collection<String> excludes) {
        Map<String, String> result = new TreeMap<>(values);
        result.keySet().removeIf(key -> !(includes.isEmpty() || matchesAny(key, includes)) || matchesAny(key, excludes));
        return result;
    }

    /**
     * Replaces values whose key matches a pattern.
     */
    public static Map<String, String> mask(Map<String, String> values, Collection<String> patterns) {
        Map<String, String> result = new TreeMap<>(values);
        result.replaceAll((key, value) -> matchesAny(key, patterns) ? MASK : value);
        return result;
    }

    private static boolean matchesAny(String key, Collection<String> patterns) {
        return patterns.stream().anyMatch(pattern -> Pattern
                .compile(Pattern.quote(pattern).replace("*", "\\E.*\\Q"), Pattern.CASE_INSENSITIVE)
                .matcher(key).matches());
    }
}
