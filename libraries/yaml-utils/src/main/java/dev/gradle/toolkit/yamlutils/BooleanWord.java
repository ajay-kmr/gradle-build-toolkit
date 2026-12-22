package dev.gradle.toolkit.yamlutils;

/**
 * An unquoted {@code yes}, {@code no}, {@code on} or {@code off}: text in YAML 1.2, but a boolean in YAML 1.1.
 *
 * @param source the name of the document
 * @param line   the line, from 1
 * @param column the column, from 1
 * @param word   the word as written
 */
public record BooleanWord(String source, int line, int column, String word) {
    /**
     * Describes the problem and how to correct it.
     */
    public String describe() {
        return source + " at line " + line + ", column " + column + ": unquoted '" + word
                + "' is text in YAML 1.2, but a boolean for tools such as Helm. Write true or false, or quote it.";
    }
}
