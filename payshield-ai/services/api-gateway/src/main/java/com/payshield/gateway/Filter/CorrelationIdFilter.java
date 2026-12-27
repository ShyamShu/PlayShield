
package com.payshield.gateway.Filter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Correlation-ID";

    private static final Pattern VALID_CORRELATION_ID =
            Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String correlationId = resolveCorrelationId(request);

        try {
            MDC.put("correlationId", correlationId);

            response.setHeader(HEADER_NAME, correlationId);

            HttpServletRequest wrappedRequest =
                    new CorrelationIdRequestWrapper(
                            request,
                            correlationId
                    );

            filterChain.doFilter(wrappedRequest, response);

        } finally {
            MDC.remove("correlationId");
        }
    }

    private String resolveCorrelationId(HttpServletRequest request) {

        String suppliedId = request.getHeader(HEADER_NAME);

        if (suppliedId != null
                && VALID_CORRELATION_ID.matcher(suppliedId).matches()) {
            return suppliedId;
        }

        return UUID.randomUUID().toString();
    }

    private static class CorrelationIdRequestWrapper
            extends HttpServletRequestWrapper {

        private final String correlationId;

        CorrelationIdRequestWrapper(
                HttpServletRequest request,
                String correlationId
        ) {
            super(request);
            this.correlationId = correlationId;
        }

        @Override
        public String getHeader(String name) {

            if (HEADER_NAME.equalsIgnoreCase(name)) {
                return correlationId;
            }

            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {

            if (HEADER_NAME.equalsIgnoreCase(name)) {
                return Collections.enumeration(
                        List.of(correlationId)
                );
            }

            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {

            Set<String> names = new LinkedHashSet<>();

            Enumeration<String> existing = super.getHeaderNames();

            while (existing.hasMoreElements()) {

                String name = existing.nextElement();

                if (!HEADER_NAME.equalsIgnoreCase(name)) {
                    names.add(name);
                }
            }

            names.add(HEADER_NAME);

            return Collections.enumeration(names);
        }
    }
}
