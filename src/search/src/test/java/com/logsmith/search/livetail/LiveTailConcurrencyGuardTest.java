package com.logsmith.search.livetail;

import com.logsmith.search.config.LiveTailProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LiveTailConcurrencyGuardTest {

    private LiveTailProperties props(int tenant, int userService) {
        return new LiveTailProperties(tenant, userService, 200, 1000, 30, 15, 30);
    }

    @Test
    void acquireSucceedsUnderLimits() {
        LiveTailConcurrencyGuard guard = new LiveTailConcurrencyGuard(props(3, 2));
        LiveTailConcurrencyGuard.AcquireResult r = guard.acquire("t1", "s1", "u1");
        assertTrue(r.success());
    }

    @Test
    void exceedingUserServiceCapReturnsFailure() {
        LiveTailConcurrencyGuard guard = new LiveTailConcurrencyGuard(props(10, 2));
        assertTrue(guard.acquire("t1", "s1", "u1").success());
        assertTrue(guard.acquire("t1", "s1", "u1").success());
        LiveTailConcurrencyGuard.AcquireResult r = guard.acquire("t1", "s1", "u1");
        assertFalse(r.success());
        assertEquals("user-service", r.scope());
        assertEquals(2, r.limit());
    }

    @Test
    void exceedingTenantCapReturnsFailure() {
        LiveTailConcurrencyGuard guard = new LiveTailConcurrencyGuard(props(2, 5));
        assertTrue(guard.acquire("t1", "s1", "u1").success());
        assertTrue(guard.acquire("t1", "s2", "u2").success());
        LiveTailConcurrencyGuard.AcquireResult r = guard.acquire("t1", "s3", "u3");
        assertFalse(r.success());
        assertEquals("tenant", r.scope());
        assertEquals(2, r.limit());
    }

    @Test
    void releaseReturnsPermit() {
        LiveTailConcurrencyGuard guard = new LiveTailConcurrencyGuard(props(2, 2));
        LiveTailConcurrencyGuard.AcquireResult r1 = guard.acquire("t1", "s1", "u1");
        LiveTailConcurrencyGuard.AcquireResult r2 = guard.acquire("t1", "s2", "u2");
        assertFalse(guard.acquire("t1", "s3", "u3").success());

        guard.release(r1.permit());
        assertTrue(guard.acquire("t1", "s3", "u3").success());

        guard.release(r2.permit());
    }
}
