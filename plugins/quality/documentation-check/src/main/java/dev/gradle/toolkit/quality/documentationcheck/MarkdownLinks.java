package dev.gradle.toolkit.quality.documentationcheck;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds local link targets in Markdown, outside code.
 */
final class MarkdownLinks {
    private static final Pattern INLINE = Pattern.compile("\\]\\(\\s*(?:<([^>]+)>|([^)\\s]+))[^)]*\\)");
    private static final Pattern REFERENCE = Pattern.compile("^ {0,3}\\[[^\\]]+\\]:\\s+(?:<([^>]+)>|(\\S+))");
    private static final Pattern FENCE = Pattern.compile("^\\s*(```+|~~~+).*");
    private static final Pattern EXTERNAL = Pattern.compile("^(?:[A-Za-z][A-Za-z0-9+.-]*:|//|#|/).*");

    private MarkdownLinks() {
    }

    record Link(int line, String target) {
        boolean isResolvedFrom(Path directory) {
            String path = target.replaceFirst("[#?].*", "").replace("+", "%2B");
            try {
                return Files.exists(directory.resolve(URLDecoder.decode(path, StandardCharsets.UTF_8)));
            } catch (InvalidPathException e) {
                return false;
            } catch (IllegalArgumentException e) {
                return Files.exists(directory.resolve(path));
            }
        }
    }

    static List<Link> find(String text) {
        List<Link> links = new ArrayList<>();
        String fence = null;
        int number = 0;
        for (String line : text.lines().toList()) {
            number++;
            Matcher marker = FENCE.matcher(line);
            if (marker.matches() && (fence == null || marker.group(1).startsWith(fence))) {
                fence = fence == null ? marker.group(1) : null;
                continue;
            }
            if (fence != null) {
                continue;
            }
            String prose = line.replaceAll("`[^`]*`", "");
            for (Pattern pattern : List.of(INLINE, REFERENCE)) {
                Matcher matcher = pattern.matcher(prose);
                while (matcher.find()) {
                    String target = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
                    if (!EXTERNAL.matcher(target).matches()) {
                        links.add(new Link(number, target));
                    }
                }
            }
        }
        return links;
    }
}
