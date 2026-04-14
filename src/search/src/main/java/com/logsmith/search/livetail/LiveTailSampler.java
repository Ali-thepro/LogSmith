package com.logsmith.search.livetail;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Datadog-style probabilistic sampler. EMA-smoothed incoming-rate estimate;
 * per-message coin flip with probability {@code target / incomingRate} when rate exceeds target.
 * Thread-safe.
 */
public class LiveTailSampler {

    private static final double ALPHA = 0.3;

    private final double targetRatePerSec;

    private final AtomicLong incomingInWindow = new AtomicLong(0);
    private final AtomicLong emittedInWindow = new AtomicLong(0);

    private volatile double rawRateEma = 0.0;
    private volatile double emittedRateEma = 0.0;
    private volatile double probability = 1.0;
    private volatile long lastTickNanos;

    public LiveTailSampler(double targetRatePerSec) {
        this.targetRatePerSec = targetRatePerSec <= 0 ? 1.0 : targetRatePerSec;
        this.lastTickNanos = System.nanoTime();
    }

    public boolean shouldEmit() {
        incomingInWindow.incrementAndGet();
        double p = probability;
        boolean emit = p >= 1.0 || ThreadLocalRandom.current().nextDouble() < p;
        if (emit) emittedInWindow.incrementAndGet();
        return emit;
    }

    /**
     * Called every ~1 second from the session flush tick. Rolls the window, updates the
     * EMA rate estimate, and recomputes the emit probability.
     */
    public synchronized void tick() {
        long now = System.nanoTime();
        double elapsedSec = Math.max(1e-3, (now - lastTickNanos) / 1_000_000_000.0);
        lastTickNanos = now;

        long rawInWindow = incomingInWindow.getAndSet(0);
        long emittedInWin = emittedInWindow.getAndSet(0);

        double rawInstant = rawInWindow / elapsedSec;
        double emittedInstant = emittedInWin / elapsedSec;

        rawRateEma = rawRateEma == 0.0 ? rawInstant : ALPHA * rawInstant + (1 - ALPHA) * rawRateEma;
        emittedRateEma = emittedRateEma == 0.0 ? emittedInstant : ALPHA * emittedInstant + (1 - ALPHA) * emittedRateEma;

        probability = rawRateEma <= targetRatePerSec ? 1.0 : targetRatePerSec / rawRateEma;
    }

    public Snapshot snapshot() {
        return new Snapshot(rawRateEma, emittedRateEma, probability);
    }

    public boolean isSampling() {
        return probability < 1.0;
    }

    public record Snapshot(double rawRate, double emittedRate, double probability) {}
}
