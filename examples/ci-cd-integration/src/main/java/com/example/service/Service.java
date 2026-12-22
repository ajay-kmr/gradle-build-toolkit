package com.example.service;

import org.apache.commons.lang3.StringUtils;

/**
 * A class to build.
 */
public final class Service {
    private Service() {
    }

    /**
     * Capitalizes a name.
     *
     * @param name the name
     * @return the capitalized name
     */
    public static String title(String name) {
        return StringUtils.capitalize(name);
    }
}
