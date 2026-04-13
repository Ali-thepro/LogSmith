package com.logsmith.search.livetail;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LiveTailSamplerTest {

    @Test
    void underTargetRateEmitsEverything() throws Exception {
        LiveTailSampler sampler = new LiveTailSampler(200);
        for (int i = 0; i < 50; i++) {
            assertTrue(sampler.shouldEmit());
        }
        // Wait so the window reflects a realistic sub-target rate (50 msgs / ~1s = 50/s).
        Thread.sleep(1100);
        sampler.tick();
        assertFalse(sampler.isSampling());
        assertEquals(1.0, sampler.snapshot().probability(), 0.001);
    }

    @Test
    void overTargetRateEngagesSampling() throws Exception {
        LiveTailSampler sampler = new LiveTailSampler(10);
        // burn many messages into the window in a short time span
        for (int i = 0; i < 1000; i++) {
            sampler.shouldEmit();
        }
        Thread.sleep(5);
        sampler.tick();
        assertTrue(sampler.isSampling());
        assertTrue(sampler.snapshot().probability() < 1.0);
        assertTrue(sampler.snapshot().probability() > 0.0);
    }

    @Test
    void samplingDisengagesWhenRateDrops() throws Exception {
        LiveTailSampler sampler = new LiveTailSampler(100);
        for (int i = 0; i < 5000; i++) {
            sampler.shouldEmit();
        }
        Thread.sleep(5);
        sampler.tick();
        assertTrue(sampler.isSampling());

        // Very low rate window - should converge back to 1.0 after repeated ticks
        for (int t = 0; t < 40; t++) {
            sampler.shouldEmit();
            Thread.sleep(110);
            sampler.tick();
        }
        assertFalse(sampler.isSampling());
    }

    @Test
    void zeroTargetDefaultsToOne() {
        LiveTailSampler sampler = new LiveTailSampler(0);
        assertTrue(sampler.shouldEmit());
        sampler.tick();
    }
}
