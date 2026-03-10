package com.logsmith.core.parser;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Preprocesses user-friendly Grok patterns by auto-escaping literal text between
 * {@code %{PATTERN:name}} tokens. Users write patterns with plain text (brackets,
 * dashes, etc.) and this preprocessor handles the regex escaping automatically.
 *
 * <p>Supports the "star trick" - patterns ending with {@code %{GREEDYDATA:...}} or
 * {@code .*} will match anything after the last token, allowing incremental pattern building.
 */
public final class GrokPatternPreprocessor {

    private static final Pattern GROK_TOKEN = Pattern.compile("%\\{[^}]+}");
    private static final String REGEX_SPECIAL_CHARS = "\\[]().*+?|^$-{}";

    private GrokPatternPreprocessor() {
    }

    /**
     * Preprocess a user-friendly Grok pattern into valid Grok syntax.
     * Literal text segments between %{...} tokens are regex-escaped and
     * whitespace runs are replaced with {@code \s+}.
     */
    public static String preprocess(String pattern) {
        if (pattern == null || pattern.isBlank()) {
            return pattern;
        }

        List<Segment> segments = tokenize(pattern);
        StringBuilder result = new StringBuilder();

        for (Segment segment : segments) {
            if (segment.isToken()) {
                result.append(segment.text());
            } else {
                result.append(escapeLiteral(segment.text()));
            }
        }

        return result.toString();
    }

    public static List<Segment> tokenize(String pattern) {
        List<Segment> segments = new ArrayList<>();
        Matcher matcher = GROK_TOKEN.matcher(pattern);
        int lastEnd = 0;

        while (matcher.find()) {
            if (matcher.start() > lastEnd) {
                segments.add(new Segment(pattern.substring(lastEnd, matcher.start()), false));
            }
            segments.add(new Segment(matcher.group(), true));
            lastEnd = matcher.end();
        }

        if (lastEnd < pattern.length()) {
            segments.add(new Segment(pattern.substring(lastEnd), false));
        }

        return segments;
    }

    public static String escapeLiteral(String literal) {
        if (literal.isEmpty()) {
            return literal;
        }

        StringBuilder result = new StringBuilder();
        int i = 0;

        while (i < literal.length()) {
            char c = literal.charAt(i);

            if (Character.isWhitespace(c)) {
                // Consume consecutive whitespace, replace with \s+
                while (i < literal.length() && Character.isWhitespace(literal.charAt(i))) {
                    i++;
                }
                result.append("\\s+");
            } else if (REGEX_SPECIAL_CHARS.indexOf(c) >= 0) {
                result.append('\\').append(c);
                i++;
            } else {
                result.append(c);
                i++;
            }
        }

        return result.toString();
    }

    /**
     * Extract user-named fields from a grok pattern.
     * Only tokens with explicit names like {@code %{PATTERN:name}} produce a field name.
     * Bare tokens like {@code %{IP}} are excluded.
     */
    public static Set<String> extractNamedFields(String pattern) {
        Set<String> fields = new LinkedHashSet<>();
        if (pattern == null || pattern.isBlank()) {
            return fields;
        }
        Matcher matcher = GROK_TOKEN.matcher(pattern);
        while (matcher.find()) {
            String token = matcher.group();
            // Token format: %{PATTERN:name} or %{PATTERN:name:type}
            String inner = token.substring(2, token.length() - 1);
            int colonIdx = inner.indexOf(':');
            if (colonIdx > 0 && colonIdx < inner.length() - 1) {
                String fieldName = inner.substring(colonIdx + 1);
                // Handle %{PATTERN:name:type} - take only the name part
                int secondColon = fieldName.indexOf(':');
                if (secondColon > 0) {
                    fieldName = fieldName.substring(0, secondColon);
                }
                fields.add(fieldName);
            }
        }
        return fields;
    }

    public record Segment(String text, boolean isToken) {
    }
}
