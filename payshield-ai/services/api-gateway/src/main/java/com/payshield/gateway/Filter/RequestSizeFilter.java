
package com.payshield.gateway.Filter;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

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
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 3)
public class RequestSizeFilter extends OncePerRequestFilter {

    private final ObjectMapper objectMapper;
    private final GatewayProperties gatewayProperties;

    public RequestSizeFilter(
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

        String method = request.getMethod();

        boolean bodyMethod =
                "POST".equalsIgnoreCase(method)
                || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method);

        if (!bodyMethod) {
            filterChain.doFilter(request, response);
            return;
        }

        long maxBodyBytes = gatewayProperties.maxBodyBytes();
        long contentLength = request.getContentLengthLong();

        if (contentLength < 0) {
            writeError(
                    request,
                    response,
                    411,
                    "Length Required",
                    "CONTENT_LENGTH_REQUIRED",
                    "Content-Length header is required."
            );
            return;
        }

        if (contentLength > maxBodyBytes) {
            writePayloadTooLarge(request, response);
            return;
        }

        // Read at most maximum size plus one byte.
        byte[] body = request.getInputStream()
                .readNBytes(Math.toIntExact(maxBodyBytes + 1));

        if (body.length > maxBodyBytes) {
            writePayloadTooLarge(request, response);
            return;
        }

        if (body.length != contentLength) {
            writeError(
                    request,
                    response,
                    400,
                    "Bad Request",
                    "INVALID_CONTENT_LENGTH",
                    "Request body size does not match Content-Length."
            );
            return;
        }

        HttpServletRequest wrappedRequest =
                new CachedBodyRequestWrapper(request, body);

        filterChain.doFilter(wrappedRequest, response);
    }

    private void writePayloadTooLarge(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        writeError(
                request,
                response,
                413,
                "Payload Too Large",
                "REQUEST_BODY_TOO_LARGE",
                "Request body cannot exceed "
                        + gatewayProperties.maxBodyBytes() + " bytes."
        );
    }

    private void writeError(
            HttpServletRequest request,
            HttpServletResponse response,
            int status,
            String error,
            String code,
            String message
    ) throws IOException {

        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        ApiErrorResponse apiError = new ApiErrorResponse(
                status,
                error,
                code,
                message,
                request.getRequestURI(),
                MDC.get("correlationId")
        );

        objectMapper.writeValue(response.getOutputStream(), apiError);
    }

    private static class CachedBodyRequestWrapper
            extends HttpServletRequestWrapper {

        private final byte[] body;

        CachedBodyRequestWrapper(
                HttpServletRequest request,
                byte[] body
        ) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {

            ByteArrayInputStream inputStream =
                    new ByteArrayInputStream(body);

            return new ServletInputStream() {

                @Override
                public int read() {
                    return inputStream.read();
                }

                @Override
                public boolean isFinished() {
                    return inputStream.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    throw new UnsupportedOperationException(
                            "Non-blocking reads are not supported."
                    );
                }
            };
        }

        @Override
        public BufferedReader getReader() {

            Charset charset;

            try {
                charset = Charset.forName(getCharacterEncoding());
            } catch (Exception exception) {
                charset = StandardCharsets.UTF_8;
            }

            return new BufferedReader(
                    new InputStreamReader(getInputStream(), charset)
            );
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }
    }
}
