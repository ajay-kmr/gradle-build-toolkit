package dev.gradle.toolkit.yamlutils;

import java.io.IOException;

/**
 * Thrown for malformed YAML, with its position.
 */
public final class YamlParseException extends IOException {
    private static final long serialVersionUID = 1L;
    /**
     * Line, from 1.
     */
    private final int line;
    /**
     * Column, from 1.
     */
    private final int column;

    /**
     * Creates the exception.
     */
    public YamlParseException(String source, int line, int column, String problem) {
        super("Invalid YAML in " + source + " at line " + line + ", column " + column + ": " + problem);
        this.line = line;
        this.column = column;
    }

    /**
     * Returns the line, from 1.
     */
    public int getLine() {
        return line;
    }

    /**
     * Returns the column, from 1.
     */
    public int getColumn() {
        return column;
    }
}
