package com.logsmith.parser;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.text.ParsePosition;

public final class TimestampValidator {

    private static final long EPOCH_SECONDS_MAX = 4_102_444_800L;
    private static final long EPOCH_MILLIS_MIN = 1_000_000_000_000L;
    private static final long EPOCH_MILLIS_MAX = 4_102_444_800_000L;
        private static final String[] COMMON_CUSTOM_FORMATS = {
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "dd/MMM/yyyy:HH:mm:ss Z",
            "MMM dd HH:mm:ss"
        };

    private TimestampValidator() {
    }

    public static boolean isValid(String value, String format) {
        if (value == null || format == null) {
            return false;
        }
        if (format.isBlank() || "AUTO".equalsIgnoreCase(format)) {
            return isValidAuto(value);
        }
        try {
            return switch (format) {
                case "ISO8601" -> validateIso8601(value);
                case "epoch_seconds" -> validateEpochSeconds(value);
                case "epoch_millis" -> validateEpochMillis(value);
                default -> validateCustomFormat(value, format);
            };
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isValidAuto(String value) {
        if (value == null) {
            return false;
        }
        try {
            if (validateIso8601(value) || validateEpochSeconds(value) || validateEpochMillis(value)) {
                return true;
            }
            for (String format : COMMON_CUSTOM_FORMATS) {
                if (validateCustomFormat(value, format)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean validateIso8601(String value) {
        try {
            java.time.Instant.parse(value);
            return true;
        } catch (Exception e1) {
            try {
                java.time.LocalDateTime.parse(value);
                return true;
            } catch (Exception e2) {
                return false;
            }
        }
    }

    private static boolean validateEpochSeconds(String value) {
        try {
            long val = Long.parseLong(value);
            return val >= 0 && val <= EPOCH_SECONDS_MAX;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean validateEpochMillis(String value) {
        try {
            long val = Long.parseLong(value);
            return val >= EPOCH_MILLIS_MIN && val <= EPOCH_MILLIS_MAX;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean validateCustomFormat(String value, String format) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format, Locale.ENGLISH);
        var pos = new ParsePosition(0);
        formatter.parseUnresolved(value, pos);
        return pos.getErrorIndex() < 0 && pos.getIndex() > 0;
    }
}
