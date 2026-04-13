package com.logsmith.search.livetail;

import com.logsmith.search.livetail.dto.FieldFilter;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LiveTailMatcherTest {

    private Map<String, Object> baseMessage() {
        return Map.of(
                "timestamp", "2026-04-11T12:00:00Z",
                "level", "ERROR",
                "message", "connection refused from 10.0.0.1",
                "raw", "2026-04-11T12:00:00Z ERROR connection refused from 10.0.0.1",
                "service", "api-gateway",
                "status", "500"
        );
    }

    @Test
    void emptyQueryMatchesEverything() {
        LiveTailMatcher matcher = new LiveTailMatcher(null, List.of(), List.of());
        assertTrue(matcher.matches(baseMessage()));
    }

    @Test
    void matchesSimpleTermOnMessage() {
        LiveTailMatcher matcher = new LiveTailMatcher("connection", List.of(), List.of());
        assertTrue(matcher.matches(baseMessage()));
    }

    @Test
    void doesNotMatchMissingTerm() {
        LiveTailMatcher matcher = new LiveTailMatcher("succeeded", List.of(), List.of());
        assertFalse(matcher.matches(baseMessage()));
    }

    @Test
    void matchesAndBooleanQuery() {
        LiveTailMatcher matcher = new LiveTailMatcher("connection AND refused", List.of(), List.of());
        assertTrue(matcher.matches(baseMessage()));
    }

    @Test
    void matchesOrBooleanQuery() {
        LiveTailMatcher matcher = new LiveTailMatcher("something OR refused", List.of(), List.of());
        assertTrue(matcher.matches(baseMessage()));
    }

    @Test
    void matchesNotBooleanQuery() {
        LiveTailMatcher matcher = new LiveTailMatcher("refused AND NOT accepted", List.of(), List.of());
        assertTrue(matcher.matches(baseMessage()));
    }

    @Test
    void matchesLeadingWildcard() {
        LiveTailMatcher matcher = new LiveTailMatcher("*nection", List.of(), List.of());
        assertTrue(matcher.matches(baseMessage()));
    }

    @Test
    void levelFilterAllowsMatching() {
        LiveTailMatcher matcher = new LiveTailMatcher(null, List.of("ERROR", "WARN"), List.of());
        assertTrue(matcher.matches(baseMessage()));
    }

    @Test
    void levelFilterBlocksNonMatching() {
        LiveTailMatcher matcher = new LiveTailMatcher(null, List.of("INFO"), List.of());
        assertFalse(matcher.matches(baseMessage()));
    }

    @Test
    void fieldFilterMatchesExactValue() {
        LiveTailMatcher matcher = new LiveTailMatcher(
                null, List.of(),
                List.of(new FieldFilter("service", "api-gateway", false)));
        assertTrue(matcher.matches(baseMessage()));
    }

    @Test
    void fieldFilterNegateBlocksMatch() {
        LiveTailMatcher matcher = new LiveTailMatcher(
                null, List.of(),
                List.of(new FieldFilter("service", "api-gateway", true)));
        assertFalse(matcher.matches(baseMessage()));
    }

    @Test
    void stateSwapAppliesNewQuery() {
        LiveTailMatcher matcher = new LiveTailMatcher("accepted", List.of(), List.of());
        assertFalse(matcher.matches(baseMessage()));
        matcher.updateState("refused", List.of(), List.of());
        assertTrue(matcher.matches(baseMessage()));
    }

    @Test
    void invalidQueryDegradesToMatchAll() {
        LiveTailMatcher matcher = new LiveTailMatcher("[[[invalid", List.of(), List.of());
        assertTrue(matcher.matches(baseMessage()));
    }
}
