package dev.gradle.toolkit.jsonutils;

import java.io.IOException;

/**
 * Thrown for malformed JSON, with its position.
 */
public final class JsonParseException extends IOException {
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
    public JsonParseException(String source, int line, int column, String problem) {
        super("Invalid JSON in " + source + " at line " + line + ", column " + column + ": " + problem);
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
