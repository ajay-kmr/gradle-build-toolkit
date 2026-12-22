package dev.gradle.toolkit.jsonutils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Deep merge of parsed documents.
 */
public final class DataMerge {
    private DataMerge() {
    }

    /**
     * Merges maps recursively. Any other value in {@code override}, including a list or null, replaces the base value.
     */
    public static Object merge(Object base, Object override) {
        if (base instanceof Map<?, ?> left && override instanceof Map<?, ?> right) {
            Map<Object, Object> result = new LinkedHashMap<>(left);
            right.forEach((key, value) -> result.put(key, left.containsKey(key) ? merge(left.get(key), value) : value));
            return result;
        }
        return override;
    }
}
