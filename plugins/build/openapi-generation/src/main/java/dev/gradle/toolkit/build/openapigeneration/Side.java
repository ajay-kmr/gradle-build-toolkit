package dev.gradle.toolkit.build.openapigeneration;

import java.util.HashMap;
import java.util.Map;

/**
 * The two sides of an API, and what the generator has to do for each.
 */
enum Side {
    SERVER("Server", "spring-boot", Map.of(
            // Only interfaces, without default methods: a missing operation is a compiler error, not a 501 response.
            "interfaceOnly", "true",
            "skipDefaultInterface", "true")),
    CLIENT("Client", "spring-http-interface", Map.of());

    private static final Map<String, String> COMMON = Map.of(
            "useSpringBoot4", "true",
            "useJackson3", "true",
            "useRecords", "true",
            "useTags", "true",
            "openApiNullable", "false",
            "documentationProvider", "none",
            "annotationLibrary", "none",
            "hideGenerationTimestamp", "true",
            // Leave null handling to the application's JSON mapper. Setting these also silences a warning for each.
            "generateJsonIncludeAnnotations", "false",
            "generateJsonSetterNullsAnnotations", "false");

    private final String title;
    private final String library;
    private final Map<String, String> options;

    Side(String title, String library, Map<String, String> options) {
        this.title = title;
        this.library = library;
        this.options = options;
    }

    String title() {
        return title;
    }

    String library() {
        return library;
    }

    Map<String, String> options() {
        Map<String, String> all = new HashMap<>(COMMON);
        all.putAll(options);
        return all;
    }

    String taskName(String name) {
        return "generate" + Character.toUpperCase(name.charAt(0)) + name.substring(1) + title;
    }
}
