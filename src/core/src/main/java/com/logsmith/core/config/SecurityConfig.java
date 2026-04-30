package com.logsmith.core.config;

import com.logsmith.core.security.InternalApiSecurityFilter;
import com.logsmith.shared.security.JwtTenantExtractor;
import com.logsmith.shared.security.TenantContextHolder;
import com.logsmith.core.security.WebhookSecurityFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtTenantExtractor jwtTenantExtractor;
    private final WebhookSecurityFilter webhookSecurityFilter;
    private final InternalApiSecurityFilter internalApiSecurityFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                        .requestMatchers("/internal/webhook/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/internal/ingestion-keys/validate").permitAll()
                        .requestMatchers(HttpMethod.GET, "/internal/users/*/permissions").permitAll()
                        .requestMatchers(HttpMethod.GET, "/internal/parser-profiles/*").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/prometheus", "/actuator/metrics").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtTenantExtractor))
                )
                .addFilterBefore(webhookSecurityFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(internalApiSecurityFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(tenantContextCleanupFilter(), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public OncePerRequestFilter tenantContextCleanupFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                            FilterChain filterChain) throws ServletException, IOException {
                try {
                    filterChain.doFilter(request, response);
                } finally {
                    TenantContextHolder.clear();
                }
            }
        };
    }
}
