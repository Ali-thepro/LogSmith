package com.logsmith.search.livetail;

import com.logsmith.search.dto.livetail.FieldFilter;
import lombok.extern.slf4j.Slf4j;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.index.memory.MemoryIndex;
import org.apache.lucene.queryparser.classic.ParseException;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.Query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * In-memory Lucene single-document matcher for live tail.
 * Thread-safe: matcher state is atomic-reference swapped for sidechannel updates.
 */
@Slf4j
public class LiveTailMatcher {

    private static final String DEFAULT_FIELD = "message";
    private static final StandardAnalyzer ANALYZER = new StandardAnalyzer();

    private final AtomicReference<MatcherState> stateRef;

    public LiveTailMatcher(String query, List<String> levels, List<FieldFilter> fieldFilters) {
        this.stateRef = new AtomicReference<>(build(query, levels, fieldFilters));
    }

    public void updateState(String query, List<String> levels, List<FieldFilter> fieldFilters) {
        stateRef.set(build(query, levels, fieldFilters));
    }

    public boolean matches(Map<String, Object> message) {
        MatcherState state = stateRef.get();

        if (!state.levels.isEmpty()) {
            Object levelObj = message.get("level");
            if (levelObj == null) return false;
            if (!state.levels.contains(String.valueOf(levelObj).toUpperCase())) return false;
        }

        if (!state.fieldFilters.isEmpty()) {
            Map<String, Object> flat = flatten(message);
            for (FieldFilter ff : state.fieldFilters) {
                Object val = flat.get(ff.field());
                boolean equal = val != null && String.valueOf(val).equals(ff.value());
                if (ff.negate() ? equal : !equal) return false;
            }
        }

        if (state.luceneQuery == null) return true;

        MemoryIndex index = new MemoryIndex();
        addFields(index, message);

        try {
            return index.search(state.luceneQuery) > 0.0f;
        } catch (Exception e) {
            log.debug("Lucene match failed: {}", e.getMessage());
            return false;
        }
    }

    private static MatcherState build(String query, List<String> levels, List<FieldFilter> fieldFilters) {
        Set<String> normalisedLevels = levels == null
                ? Collections.emptySet()
                : levels.stream().map(String::toUpperCase).collect(java.util.stream.Collectors.toCollection(HashSet::new));
        List<FieldFilter> filters = fieldFilters == null ? Collections.emptyList() : List.copyOf(fieldFilters);
        Query luceneQuery = compile(query);
        return new MatcherState(normalisedLevels, filters, luceneQuery);
    }

    private static Query compile(String queryString) {
        if (queryString == null || queryString.isBlank()) {
            return null;
        }
        try {
            QueryParser parser = new QueryParser(DEFAULT_FIELD, ANALYZER);
            parser.setAllowLeadingWildcard(true);
            parser.setSplitOnWhitespace(false);
            return parser.parse(queryString);
        } catch (ParseException e) {
            log.warn("Failed to parse live tail query '{}': {}", queryString, e.getMessage());
            return null;
        }
    }

    private static void addFields(MemoryIndex index, Map<String, Object> message) {
        for (Map.Entry<String, Object> entry : message.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (value == null) continue;
            addField(index, key, value);
        }
    }

    private static void addField(MemoryIndex index, String key, Object value) {
        if (value == null) return;

        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> nested : map.entrySet()) {
                addField(index, key + "." + String.valueOf(nested.getKey()), nested.getValue());
            }
            return;
        }

        if (value instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                addField(index, key, item);
            }
            return;
        }

        String text = String.valueOf(value);
        if (text.isEmpty()) return;
        index.addField(key, text, ANALYZER);
    }

    private static Map<String, Object> flatten(Map<String, Object> message) {
        Map<String, Object> out = new java.util.HashMap<>();
        flattenInto(out, "", message);
        return out;
    }

    @SuppressWarnings("unchecked")
    private static void flattenInto(Map<String, Object> out, String prefix, Map<String, Object> in) {
        for (Map.Entry<String, Object> entry : in.entrySet()) {
            String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            Object v = entry.getValue();
            if (v instanceof Map) {
                flattenInto(out, key, (Map<String, Object>) v);
            } else {
                out.put(key, v);
            }
        }
    }

    private record MatcherState(
            Set<String> levels,
            List<FieldFilter> fieldFilters,
            Query luceneQuery
    ) {}
}
