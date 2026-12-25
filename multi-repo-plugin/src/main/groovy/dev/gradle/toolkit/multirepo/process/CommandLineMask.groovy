package dev.gradle.toolkit.multirepo.process

import java.util.regex.Matcher
import java.util.regex.Pattern

/** Hides values that may be secret in a command line before it is logged: -P and -D values and credentials in URLs. */
class CommandLineMask {
    private static final List<String> OPTIONS = ['-P', '-D', '--project-prop', '--system-prop']
    /** An option with its name and equals sign inside a command line. Quotes may start before or after the option. */
    private static final Pattern OPTION =
            Pattern.compile(/(?<![\w-])(?:-[PD]|--(?:project|system)-prop(?![\w-]))["'\\]*[=\s]*+[^\s=]++=/)
    private static final Pattern URL_CREDENTIALS = Pattern.compile(/:\/\/[^\s\/]+@/)

    static String mask(List<String> arguments) {
        List<String> result = []
        arguments.eachWithIndex { argument, index ->
            String text = argument.toString()
            // An argument of its own may contain spaces and quotes that are part of the value.
            boolean option = OPTIONS.any { text.startsWith(it) } || (index > 0 && arguments[index - 1].toString() in OPTIONS)
            int equals = text.indexOf('=', text ==~ /(?s)--(project|system)-prop=.*/ ? text.indexOf('=') + 1 : 0)
            result << (option && equals >= 0 ? text.substring(0, equals + 1) + '***' : mask(text))
        }
        result.join(' ')
    }

    /** Masks text that contains a whole command line, such as a shell command. When in doubt, it hides too much. */
    static String mask(String text) {
        StringBuilder result = new StringBuilder()
        Matcher matcher = OPTION.matcher(text)
        int position = 0
        while (matcher.find(position)) {
            result.append(text, position, matcher.end()).append('***')
            String quote = openQuote(text, matcher.start(), matcher.end())
            position = matcher.end()
            if (quote) {
                position = endOfQuote(text, position, quote)
                if (text.startsWith(quote, position - quote.length())) result.append(quote)
            }
            position = endOfWord(text, position)
        }
        result.append(text.substring(position))
        URL_CREDENTIALS.matcher(result).replaceAll('://***@')
    }

    /** The quote that is still open where the value starts, with its backslash if it has one, or null. */
    private static String openQuote(String text, int start, int end) {
        int from = start
        while (from > 0 && text.charAt(from - 1) in ['"' as char, "'" as char, '\\' as char]) from--
        String open = null
        for (int i = from; i < end; i++) {
            String character = text.substring(i, i + 1)
            if (!(character in ['"', "'"])) continue
            if (open == null) open = (i > from && text.charAt(i - 1) == ('\\' as char) ? '\\' : '') + character
            else if (open.endsWith(character)) open = null
        }
        open
    }

    /** The position after the closing quote, or the end of the text. */
    private static int endOfQuote(String text, int start, String quote) {
        for (int i = start; i < text.length(); i++) {
            if (text.startsWith(quote, i)) return i + quote.length()
            if (quote == '"' && text.charAt(i) == ('\\' as char)) i++
        }
        text.length()
    }

    /** The position of the next space outside quotes. */
    private static int endOfWord(String text, int start) {
        int i = start
        while (i < text.length() && !Character.isWhitespace(text.charAt(i))) {
            String character = text.substring(i, i + 1)
            if (character == '\\') i = Math.min(i + 2, text.length())
            else if (character in ['"', "'"]) i = endOfQuote(text, i + 1, character)
            else i++
        }
        i
    }
}
