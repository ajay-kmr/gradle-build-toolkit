package dev.gradle.toolkit.multirepo.git

import dev.gradle.toolkit.multirepo.process.CommandLineMask

/** Splits a raw Git command at whitespace outside quotes. Quotes may start anywhere in an argument. */
class RawGitArguments {
    static List<String> parse(String command) {
        List<String> result = []
        StringBuilder current = null
        String quote = null
        (command ?: '').each { String character ->
            if (quote) {
                if (character == quote) quote = null
                else current.append(character)
            } else if (character == '"' || character == "'") {
                quote = character
                if (current == null) current = new StringBuilder()
            } else if (Character.isWhitespace(character.charAt(0))) {
                if (current != null) result << current.toString()
                current = null
            } else {
                if (current == null) current = new StringBuilder()
                current.append(character)
            }
        }
        if (quote) throw new IllegalArgumentException("Unbalanced ${quote} in Git command: ${CommandLineMask.mask(command)}")
        if (current != null) result << current.toString()
        result
    }
}
