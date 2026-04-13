package com.logsmith.search.dto.livetail;

import java.time.Instant;
import java.util.Map;

public sealed interface LiveTailEvent {

    String eventName();

    record Ready(String streamId) implements LiveTailEvent {
        @Override public String eventName() { return "ready"; }
    }

    record Log(
            String id,
            Instant timestamp,
            String level,
            String message,
            String raw,
            Map<String, Object> fields
    ) implements LiveTailEvent {
        @Override public String eventName() { return "log"; }
    }

    record Sampling(
            double rawRate,
            double emittedRate,
            double probability
    ) implements LiveTailEvent {
        @Override public String eventName() { return "sampling"; }
    }

    record Dropped(long count) implements LiveTailEvent {
        @Override public String eventName() { return "dropped"; }
    }

    record Error(String reason, String message) implements LiveTailEvent {
        @Override public String eventName() { return "error"; }
    }

    record AuthExpiring(String reason) implements LiveTailEvent {
        @Override public String eventName() { return "auth-expiring"; }
    }

    record IdleTimeout() implements LiveTailEvent {
        @Override public String eventName() { return "idle-timeout"; }
    }
}
