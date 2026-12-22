package dev.gradle.toolkit.yamlutils;

import org.snakeyaml.engine.v2.api.LoadSettings;
import org.snakeyaml.engine.v2.api.lowlevel.Parse;
import org.snakeyaml.engine.v2.events.Event;
import org.snakeyaml.engine.v2.events.ScalarEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Finds values that YAML 1.1 and 1.2 read differently. Parsed values no longer tell whether they were quoted.
 */
final class BooleanWords {
    private static final Pattern WORD = Pattern.compile("yes|Yes|YES|no|No|NO|on|On|ON|off|Off|OFF");

    /**
     * What the next node is in each open collection, from the innermost.
     */
    private enum Next {ITEM, KEY, VALUE}

    private final Deque<Next> open = new ArrayDeque<>();
    private final List<BooleanWord> found = new ArrayList<>();

    private BooleanWords() {
    }

    static List<BooleanWord> find(String text, String source) {
        BooleanWords words = new BooleanWords();
        for (Event event : new Parse(LoadSettings.builder().build()).parseString(text)) {
            words.visit(event, source);
        }
        return words.found;
    }

    private void visit(Event event, String source) {
        switch (event.getEventId()) {
            case Scalar -> {
                // A key such as "on" in a GitHub workflow is a name, not a switch.
                if (startNode() != Next.KEY) {
                    check((ScalarEvent) event, source);
                }
            }
            case Alias -> startNode();
            case SequenceStart -> {
                startNode();
                open.push(Next.ITEM);
            }
            case MappingStart -> {
                startNode();
                open.push(Next.KEY);
            }
            case SequenceEnd, MappingEnd -> open.pop();
            default -> {
            }
        }
    }

    /**
     * Returns what the node is, and moves on to the one after it.
     */
    private Next startNode() {
        if (open.isEmpty()) {
            return Next.ITEM;
        }
        Next current = open.pop();
        open.push(switch (current) {
            case ITEM -> Next.ITEM;
            case KEY -> Next.VALUE;
            case VALUE -> Next.KEY;
        });
        return current;
    }

    private void check(ScalarEvent scalar, String source) {
        if (scalar.isPlain() && scalar.getTag().isEmpty() && WORD.matcher(scalar.getValue()).matches()) {
            var start = scalar.getStartMark().orElseThrow();
            found.add(new BooleanWord(source, start.getLine() + 1, start.getColumn() + 1, scalar.getValue()));
        }
    }
}
