package com.logsmith.core.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
public class InternalApiSecurityFilter extends OncePerRequestFilter {

    private static final String SECRET_HEADER = "X-Internal-Secret";

    @Value("${logsmith.internal.secret}")
    private String internalSecret;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri.startsWith("/internal/parser-profiles/")) {
            return false;
        }
        return !uri.startsWith("/internal/users/") || !uri.endsWith("/permissions");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String providedSecret = request.getHeader(SECRET_HEADER);

        if (providedSecret == null || !providedSecret.equals(internalSecret)) {
            log.warn("Invalid or missing internal API secret from {}", request.getRemoteAddr());
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid internal API secret");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
