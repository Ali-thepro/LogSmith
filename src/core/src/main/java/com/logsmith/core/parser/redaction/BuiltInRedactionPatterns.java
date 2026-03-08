package com.logsmith.core.parser.redaction;

import java.util.regex.Pattern;

public enum BuiltInRedactionPatterns {

    EMAIL(
        Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}"),
        "[REDACTED_EMAIL]"
    ),
    IPV4(
        Pattern.compile("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b"),
        "[REDACTED_IP]"
    ),
    IPV6(
        Pattern.compile("(?i)(?:[0-9a-f]{1,4}:){7}[0-9a-f]{1,4}|(?:[0-9a-f]{1,4}:){1,7}:|::(?:[0-9a-f]{1,4}:){0,5}[0-9a-f]{1,4}"),
        "[REDACTED_IPV6]"
    ),
    CREDIT_CARD(
        Pattern.compile("\\b(?:\\d[ \\-]*?){13,19}\\b"),
        "[REDACTED_CC]"
    ),
    SSN(
        Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b"),
        "[REDACTED_SSN]"
    );

    private final Pattern pattern;
    private final String defaultReplacement;

    BuiltInRedactionPatterns(Pattern pattern, String defaultReplacement) {
        this.pattern = pattern;
        this.defaultReplacement = defaultReplacement;
    }

    public Pattern getPattern() {
        return pattern;
    }

    public String getDefaultReplacement() {
        return defaultReplacement;
    }
}
