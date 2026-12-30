
package com.payshield.gateway.Filter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import tools.jackson.databind.ObjectMapper;

import com.payshield.gateway.Exception.ApiErrorResponse;
import com.payshield.gateway.Properties.GatewayProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log =
            LoggerFactory.getLogger(RateLimitFilter.class);

    private static final long WINDOW_MS = 60_000L;
    private static final int MAX_COUNTERS = 100_000;

    private final ConcurrentHashMap<String, Counter> counters =
            new ConcurrentHashMap<>();

    private final Object counterCreationLock = new Object();

    private final AtomicLong requestSequence = new AtomicLong();

    private final ObjectMapper objectMapper;
    private final GatewayProperties gatewayProperties;

    public RateLimitFilter(
            ObjectMapper objectMapper,
            GatewayProperties gatewayProperties
    ) {
        this.objectMapper = objectMapper;
        this.gatewayProperties = gatewayProperties;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getRequestURI();

        if (!path.startsWith("/api/v1/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String category = getCategory(request);
        int limit = getLimit(category);

        String clientIp = resolveClientIp(request);
        String counterKey = category + ":" + clientIp;

        long currentTime = System.currentTimeMillis();
        long windowStart = (currentTime / WINDOW_MS) * WINDOW_MS;

        if (requestSequence.incrementAndGet() % 1000 == 0) {
            cleanupExpiredCounters(windowStart);
        }

        Integer requestCount = incrementCounter(
                counterKey,
                windowStart
        );

        // If capacity is exhausted, fail open for new clients.
        // Existing counters continue to be enforced.
        if (requestCount == null) {
            log.warn(
                    "Rate limiter capacity reached. Allowing request without rate-limit counter. clientIp={}, path={}",
                    clientIp,
                    path
            );

            filterChain.doFilter(request, response);
            return;
        }

        if (requestCount > limit) {

            long retryAfterSeconds = Math.max(
                    1,
                    (windowStart + WINDOW_MS - currentTime + 999) / 1000
            );

            response.setHeader(
                    "Retry-After",
                    String.valueOf(retryAfterSeconds)
            );

            log.warn(
                    "Rate limit exceeded. category={}, clientIp={}, path={}",
                    category,
                    clientIp,
                    path
            );

            writeRateLimitError(request, response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private Integer incrementCounter(
            String counterKey,
            long windowStart
    ) {

        Counter existing = counters.get(counterKey);

        if (existing != null) {
            return counters.compute(counterKey, (key, current) -> {
                if (current == null
                        || current.windowStart() != windowStart) {
                    return new Counter(windowStart, 1);
                }

                return new Counter(
                        windowStart,
                        current.count() + 1
                );
            }).count();
        }

        synchronized (counterCreationLock) {

            existing = counters.get(counterKey);

            if (existing != null) {
                return counters.compute(counterKey, (key, current) -> {
                    if (current == null
                            || current.windowStart() != windowStart) {
                        return new Counter(windowStart, 1);
                    }

                    return new Counter(
                            windowStart,
                            current.count() + 1
                    );
                }).count();
            }

            if (counters.size() >= MAX_COUNTERS) {
                cleanupExpiredCounters(windowStart);
            }

            if (counters.size() >= MAX_COUNTERS) {
                return null;
            }

            Counter newCounter = new Counter(windowStart, 1);
            counters.put(counterKey, newCounter);

            return newCounter.count();
        }
    }

    private String getCategory(HttpServletRequest request) {

        String path = request.getRequestURI();
        String method = request.getMethod();

        if ("POST".equalsIgnoreCase(method)
                && "/api/v1/auth/login".equals(path)) {
            return "LOGIN";
        }

        if ("POST".equalsIgnoreCase(method)
                && "/api/v1/auth/refresh".equals(path)) {
            return "REFRESH";
        }

        return "GENERAL";
    }

    private int getLimit(String category) {

        return switch (category) {
            case "LOGIN" ->
                    gatewayProperties.rateLimit().loginPerMinute();

            case "REFRESH" ->
                    gatewayProperties.rateLimit().refreshPerMinute();

            default ->
                    gatewayProperties.rateLimit().generalPerMinute();
        };
    }

    private String resolveClientIp(HttpServletRequest request) {

        if (gatewayProperties.trustForwardedFor()) {

            String forwardedFor =
                    request.getHeader("X-Forwarded-For");

            if (forwardedFor != null && !forwardedFor.isBlank()) {

                String firstIp = forwardedFor.split(",")[0].trim();

                if (!firstIp.isBlank()) {
                    return firstIp;
                }
            }
        }

        return request.getRemoteAddr();
    }

    private void cleanupExpiredCounters(long currentWindowStart) {

        counters.entrySet().removeIf(entry ->
                entry.getValue().windowStart() < currentWindowStart
        );
    }

    private void writeRateLimitError(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        response.setStatus(429);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ApiErrorResponse error = new ApiErrorResponse(
                429,
                "Too Many Requests",
                "RATE_LIMIT_EXCEEDED",
                "Too many requests. Please try again later.",
                request.getRequestURI(),
                MDC.get("correlationId")
        );

        objectMapper.writeValue(response.getOutputStream(), error);
    }

    private record Counter(
            long windowStart,
            int count
    ) {}
}
