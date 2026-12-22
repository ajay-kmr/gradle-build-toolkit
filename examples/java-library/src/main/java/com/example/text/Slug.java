package com.example.text;

import java.util.Locale;

/**
 * Creates URL-friendly names.
 */
public final class Slug {
    private Slug() {
    }

    /**
     * Converts text to lower-case words joined by hyphens.
     *
     * @param text the text
     * @return the slug
     */
    public static String of(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }
}
