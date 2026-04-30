package com.logsmith.normaliser.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.logsmith.normaliser.metrics.NormaliserMetrics;
import com.logsmith.parser.dto.ParserProfileDto;
import com.logsmith.parser.ParsingEngine;
import com.logsmith.parser.ParsingEngineFactory;
import com.logsmith.parser.dto.RedactionRulesDto;
import com.logsmith.parser.dto.RedactionRulesDto.RedactionRule;
import com.logsmith.parser.model.LogWrapper;
import com.logsmith.parser.model.TimestampSource;
import com.logsmith.parser.redaction.RedactionEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class NormalisationService {

    private static final Set<String> SYSTEM_FIELDS = Set.of(
            "@timestamp", "tenant_id", "service_id", "ingested_at",
            "raw", "parser_profile_version"
    );

    // Sentinels stored in the pattern cache for non-pattern parse paths.
    private static final String ISO_NATIVE_SENTINEL = "__iso_native__";
    private static final String EPOCH_MILLIS_SENTINEL = "__epoch_millis__";
    private static final String EPOCH_SECONDS_SENTINEL = "__epoch_seconds__";

    private final ParsingEngineFactory parsingEngineFactory;
    private final RedactionEngine redactionEngine;
    private final JsonMapper jsonMapper;
    private final NormaliserMetrics metrics;

    // Per-profile memoisation of the timestamp pattern (or sentinel) that last
    // parsed successfully. Cuts the Auto-mode cost from O(FALLBACK_FORMATS) per
    // line to a single parse attempt after the first hit. Version is part of
    // the key so profile edits invalidate automatically.
    private final Cache<String, String> tsPatternCache = Caffeine.newBuilder()
            .expireAfterAccess(Duration.ofHours(1))
            .maximumSize(500)
            .build();

    private static String cacheKey(ParserProfileDto profile) {
        return profile.getId() + ":" + profile.getVersion();
    }

    public Map<String, Object> normalise(LogWrapper wrapper, ParserProfileDto profile) {
        String rawLine = extractRawLine(wrapper);

        ParsingEngine engine = parsingEngineFactory.getEngine(profile.getFormat());
        long parseStart = System.nanoTime();
        Map<String, Object> parsed;
        try {
            parsed = engine.parse(rawLine, profile.getParsingRules());
            metrics.recordParse(String.valueOf(profile.getId()), true, System.nanoTime() - parseStart);
        } catch (RuntimeException ex) {
            metrics.recordParse(String.valueOf(profile.getId()), false, System.nanoTime() - parseStart);
            throw ex;
        }

        Map<String, Object> redacted = redactionEngine.applyRedaction(parsed, profile.getRedactionRules());

        String redactedRaw = redactRawLine(rawLine, profile.getRedactionRules());

        String timestamp = extractTimestamp(redacted, profile, wrapper);

        return buildDocument(wrapper, profile, redacted, redactedRaw, timestamp);
    }

    private String extractRawLine(LogWrapper wrapper) {
        Object payload = wrapper.getPayload();
        if (payload instanceof String str) {
            return str;
        }
        try {
            return jsonMapper.writeValueAsString(payload);
        } catch (Exception e) {
            return String.valueOf(payload);
        }
    }

    private String redactRawLine(String rawLine, String redactionRulesJson) {
        if (redactionRulesJson == null || redactionRulesJson.isBlank()) {
            return rawLine;
        }
        try {
            RedactionRulesDto rulesDto = jsonMapper.readValue(redactionRulesJson, RedactionRulesDto.class);
            return redactionEngine.redactString(rawLine, rulesDto);
        } catch (Exception e) {
            log.warn("Failed to redact raw line: {}", e.getMessage());
            return rawLine;
        }
    }

    private String extractTimestamp(Map<String, Object> parsed, ParserProfileDto profile,
                                    LogWrapper wrapper) {
        if (profile.getTimestampSource() == TimestampSource.FIELD
                && profile.getTimestampField() != null
                && parsed.containsKey(profile.getTimestampField())) {
            Object ts = parsed.get(profile.getTimestampField());
            if (ts != null) {
                String raw = String.valueOf(ts);
                String iso = tryConvertToIso(raw, profile.getTimestampFormat(), profile);
                if (iso != null) {
                    return iso;
                }
                log.warn("Failed to parse timestamp value '{}' using format '{}'; falling back to ingestedAt",
                        raw, profile.getTimestampFormat());
            }
        }
        return wrapper.getIngestedAt();
    }

    /**
     * Converts a raw timestamp string into an ISO 8601 instant, using the provided
     * {@code timestampFormat} pattern. Returns {@code null} when parsing fails so
     * callers can fall back to ingest-time.
     *
     * <p>Supports any valid {@link DateTimeFormatter} pattern and also the common
     * case where the value is already an ISO-8601 string (no explicit pattern).
     * When the parsed value lacks a time zone, UTC is assumed. When the pattern
     * has no date component (e.g. RFC 3164 syslog), the current year is used.
     */
    /**
     * Common non-ISO formats tried when the profile has no explicit
     * {@code timestampFormat} (or the configured format fails). Ordered from most
     * specific to most lenient so shorter patterns don't greedily match richer values.
     */
    private static final List<String> FALLBACK_FORMATS = List.of(
            "dd/MMM/yyyy:HH:mm:ss Z",          // Apache/Nginx access log
            "dd/MMM/yyyy HH:mm:ss",            // Werkzeug/Flask dev-server access log (space separator, no zone)
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",    // ISO with ms and colon zone
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",      // ISO with ms and numeric zone
            "yyyy-MM-dd'T'HH:mm:ssXXX",        // ISO without ms, colon zone
            "yyyy-MM-dd'T'HH:mm:ssZ",          // ISO without ms, numeric zone
            "yyyy-MM-dd HH:mm:ss.SSSZ",        // space-separated with ms + zone
            "yyyy-MM-dd HH:mm:ssZ",            // space-separated + zone
            "yyyy-MM-dd HH:mm:ss,SSS",         // Python asctime / Log4j %d{DEFAULT}, comma-separated ms (no zone -> UTC)
            "yyyy-MM-dd HH:mm:ss.SSS",         // space-separated with ms (no zone -> UTC)
            "yyyy-MM-dd HH:mm:ss",             // space-separated (no zone -> UTC)
            "yyyy/MM/dd - HH:mm:ss",           // Gin default access log
            "MMdd HH:mm:ss.SSSSSS",            // glog default prefix (no year; year defaulted to current)
            "MMM  d HH:mm:ss",                 // RFC 3164 syslog (single-digit day, double space)
            "MMM d HH:mm:ss",                  // RFC 3164 syslog (single space)
            "MMM dd HH:mm:ss"                  // RFC 3164 syslog (padded day)
    );

    private String tryConvertToIso(String raw, String timestampFormat, ParserProfileDto profile) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        String key = cacheKey(profile);

        // Fast path: replay the pattern (or sentinel) that last parsed successfully
        // for this profile. Avoids walking FALLBACK_FORMATS per line in Auto mode.
        String cached = tsPatternCache.getIfPresent(key);
        if (cached != null) {
            String hit = tryWithCached(trimmed, cached);
            if (hit != null) {
                return hit;
            }
            // Cached pattern no longer matches (log shape drift or profile reconfig);
            // fall through and re-detect, overwriting the entry on success.
        }

        // 1) Numeric epoch values (seconds or milliseconds) - common for JSON logs.
        String epoch = tryParseEpoch(trimmed, timestampFormat);
        if (epoch != null) {
            tsPatternCache.put(key, epochSentinelFor(trimmed, timestampFormat));
            return epoch;
        }

        // 2) Explicit pattern configured on the profile.
        if (timestampFormat != null && !timestampFormat.isBlank()
                && !"ISO8601".equalsIgnoreCase(timestampFormat)) {
            String parsed = tryParseWithPattern(trimmed, timestampFormat);
            if (parsed != null) {
                tsPatternCache.put(key, timestampFormat);
                return parsed;
            }
        }

        // 3) ISO 8601 (Instant.parse / ISO_DATE_TIME).
        String iso = tryParseIsoInstant(trimmed);
        if (iso != null) {
            tsPatternCache.put(key, ISO_NATIVE_SENTINEL);
            return iso;
        }

        // 4) Auto-detect: walk through a list of well-known log formats. This makes
        //    the normaliser tolerant of profiles created without an explicit format
        //    (the "Auto" option in the UI) and of flog/Apache/Nginx/syslog inputs.
        for (String pattern : FALLBACK_FORMATS) {
            String parsed = tryParseWithPattern(trimmed, pattern);
            if (parsed != null) {
                tsPatternCache.put(key, pattern);
                return parsed;
            }
        }

        return null;
    }

    private String tryWithCached(String trimmed, String cached) {
        return switch (cached) {
            case ISO_NATIVE_SENTINEL -> tryParseIsoInstant(trimmed);
            case EPOCH_MILLIS_SENTINEL -> tryParseEpoch(trimmed, "epoch_millis");
            case EPOCH_SECONDS_SENTINEL -> tryParseEpoch(trimmed, "epoch_seconds");
            default -> tryParseWithPattern(trimmed, cached);
        };
    }

    private static String epochSentinelFor(String raw, String timestampFormat) {
        if ("epoch_millis".equalsIgnoreCase(timestampFormat)) {
            return EPOCH_MILLIS_SENTINEL;
        }
        if ("epoch_seconds".equalsIgnoreCase(timestampFormat)) {
            return EPOCH_SECONDS_SENTINEL;
        }
        // Auto-detected numeric epoch: pick the right sentinel by magnitude so
        // the fast-path on the next line doesn't have to re-sniff.
        String digits = raw.contains(".") ? raw.substring(0, raw.indexOf('.')) : raw;
        try {
            return Long.parseLong(digits) > 10_000_000_000L
                    ? EPOCH_MILLIS_SENTINEL
                    : EPOCH_SECONDS_SENTINEL;
        } catch (NumberFormatException e) {
            return EPOCH_SECONDS_SENTINEL;
        }
    }

    private String tryParseEpoch(String raw, String timestampFormat) {
        boolean explicitSeconds = "epoch_seconds".equalsIgnoreCase(timestampFormat);
        boolean explicitMillis = "epoch_millis".equalsIgnoreCase(timestampFormat);
        boolean numericOnly = raw.chars().allMatch(c -> Character.isDigit(c) || c == '.');

        if (!explicitSeconds && !explicitMillis && !numericOnly) {
            return null;
        }

        try {
            if (explicitMillis) {
                return Instant.ofEpochMilli(Long.parseLong(raw)).toString();
            }
            if (explicitSeconds) {
                // Support fractional seconds too.
                double secs = Double.parseDouble(raw);
                long millis = (long) (secs * 1000.0);
                return Instant.ofEpochMilli(millis).toString();
            }
            // fallback: 13+ digits ~ milliseconds; 10 digits ~ seconds.
            long asLong = Long.parseLong(raw.contains(".") ? raw.substring(0, raw.indexOf('.')) : raw);
            if (asLong > 10_000_000_000L) {
                return Instant.ofEpochMilli(asLong).toString();
            }
            return Instant.ofEpochSecond(asLong).toString();
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String tryParseWithPattern(String raw, String pattern) {
        try {
            DateTimeFormatter formatter = new DateTimeFormatterBuilder()
                    .appendPattern(pattern)
                    .parseDefaulting(ChronoField.YEAR_OF_ERA, LocalDate.now(ZoneOffset.UTC).getYear())
                    .parseDefaulting(ChronoField.MONTH_OF_YEAR, 1)
                    .parseDefaulting(ChronoField.DAY_OF_MONTH, 1)
                    .parseDefaulting(ChronoField.HOUR_OF_DAY, 0)
                    .parseDefaulting(ChronoField.MINUTE_OF_HOUR, 0)
                    .parseDefaulting(ChronoField.SECOND_OF_MINUTE, 0)
                    .toFormatter(Locale.ENGLISH);

            TemporalAccessor parsed = formatter.parse(raw);
            Instant instant;
            if (parsed.isSupported(ChronoField.INSTANT_SECONDS)) {
                instant = Instant.from(parsed);
            } else {
                LocalDateTime ldt = LocalDateTime.from(parsed);
                instant = ldt.toInstant(ZoneOffset.UTC);
            }
            return instant.toString();
        } catch (Exception ignored) {
            return null;
        }
    }

    private String tryParseIsoInstant(String raw) {
        try {
            return Instant.parse(raw).toString();
        } catch (Exception ignored) {
            try {
                TemporalAccessor parsed = DateTimeFormatter.ISO_DATE_TIME.parseBest(
                        raw, Instant::from, LocalDateTime::from);
                if (parsed instanceof Instant instant) {
                    return instant.toString();
                }
                if (parsed instanceof LocalDateTime ldt) {
                    return ldt.toInstant(ZoneOffset.UTC).toString();
                }
            } catch (Exception ignored2) {
                // fall through
            }
        }
        return null;
    }

    private Map<String, Object> buildDocument(LogWrapper wrapper, ParserProfileDto profile,
                                               Map<String, Object> parsed, String redactedRaw,
                                               String timestamp) {
        Map<String, Object> doc = new LinkedHashMap<>();

        doc.put("@timestamp", timestamp);
        doc.put("tenant_id", wrapper.getTenantId().toString());
        doc.put("service_id", wrapper.getServiceId().toString());
        doc.put("ingested_at", wrapper.getIngestedAt());
        doc.put("raw", redactedRaw);
        doc.put("parser_profile_version", profile.getVersion());

        for (Map.Entry<String, Object> entry : parsed.entrySet()) {
            if (!SYSTEM_FIELDS.contains(entry.getKey())) {
                doc.put(entry.getKey(), entry.getValue());
            }
        }

        return doc;
    }
}
