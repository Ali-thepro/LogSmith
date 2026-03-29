package com.logsmith.search.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class RequestContextTestUtils {
    public static void setPostgresTenantIdHeader(String tenantId) {
        HttpServletRequest mockRequest = mock(HttpServletRequest.class);
        when(mockRequest.getHeader("X-Postgres-Tenant-Id")).thenReturn(tenantId);

        ServletRequestAttributes attributes = new ServletRequestAttributes(mockRequest);
        RequestContextHolder.setRequestAttributes(attributes);
    }

    public static void clearRequestContext() {
        RequestContextHolder.resetRequestAttributes();
    }
}
