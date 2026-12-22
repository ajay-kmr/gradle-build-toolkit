package dev.gradle.toolkit.metadatautils;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Identifies a project version.
 *
 * @param group   the group
 * @param name    the name
 * @param version the version
 */
public record ProjectCoordinates(String group, String name, String version) implements Serializable {
    /**
     * Returns an ordered map, for writing.
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("group", group);
        map.put("name", name);
        map.put("version", version);
        return map;
    }
}
