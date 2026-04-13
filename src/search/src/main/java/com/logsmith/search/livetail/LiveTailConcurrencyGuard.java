package com.logsmith.search.livetail;

import com.logsmith.search.config.LiveTailProperties;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;

/**
 * In-memory concurrency caps for live tail sessions.
 * - At most N concurrent sessions per tenant.
 * - At most M concurrent sessions per (tenant, service, user).
 */
@Component
public class LiveTailConcurrencyGuard {

    private final int maxPerTenant;
    private final int maxPerUserService;

    private final ConcurrentHashMap<String, Semaphore> tenantSemaphores = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Semaphore> userServiceSemaphores = new ConcurrentHashMap<>();

    public LiveTailConcurrencyGuard(LiveTailProperties props) {
        this.maxPerTenant = props.maxPerTenant();
        this.maxPerUserService = props.maxPerUserService();
    }

    public AcquireResult acquire(String tenantId, String serviceId, String userId) {
        Semaphore tenantSem = tenantSemaphores.computeIfAbsent(tenantId, k -> new Semaphore(maxPerTenant, true));
        if (!tenantSem.tryAcquire()) {
            return new AcquireResult(false, "tenant", maxPerTenant,
                    maxPerTenant - tenantSem.availablePermits(), null);
        }

        String userServiceKey = userServiceKey(tenantId, serviceId, userId);
        Semaphore userSem = userServiceSemaphores.computeIfAbsent(userServiceKey, k -> new Semaphore(maxPerUserService, true));
        if (!userSem.tryAcquire()) {
            tenantSem.release();
            return new AcquireResult(false, "user-service", maxPerUserService,
                    maxPerUserService - userSem.availablePermits(), null);
        }

        Permit permit = new Permit(tenantSem, userSem);
        return new AcquireResult(true, null, 0, 0, permit);
    }

    public void release(Permit permit) {
        if (permit == null) return;
        try {
            permit.tenantSem.release();
        } finally {
            permit.userServiceSem.release();
        }
    }

    private static String userServiceKey(String tenantId, String serviceId, String userId) {
        return tenantId + "|" + serviceId + "|" + userId;
    }

    public record AcquireResult(
            boolean success,
            String scope,
            int limit,
            int current,
            Permit permit
    ) {}

    public static final class Permit {
        final Semaphore tenantSem;
        final Semaphore userServiceSem;
        Permit(Semaphore tenantSem, Semaphore userServiceSem) {
            this.tenantSem = tenantSem;
            this.userServiceSem = userServiceSem;
        }
    }
}
