package com.payshield.identity.Controller;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.payshield.identity.Exception.InvalidRefreshTokenException;
import com.payshield.identity.Services.AuthService;
import com.payshield.identity.dto.request.LoginRequest;
import com.payshield.identity.dto.request.RefreshTokenRequest;
import com.payshield.identity.dto.request.RegisterRequest;
import com.payshield.identity.dto.response.AuthResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE = "refreshToken";
    private static final String COOKIE_PATH = "/api/v1/auth";
    private static final Duration REFRESH_TTL = Duration.ofSeconds(604800);

    private final AuthService authService;
    private final boolean secureCookie;

    public AuthController(
            AuthService authService,
            @Value("${app.auth.cookie-secure:true}") boolean secureCookie) {
        this.authService = authService;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        return withRefreshCookie(HttpStatus.CREATED, authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return withRefreshCookie(HttpStatus.OK, authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String token) {

        if (token == null || token.isBlank()) {
            throw new InvalidRefreshTokenException("Refresh token is missing");
        }

        AuthResponse response = authService.refresh(new RefreshTokenRequest(token));

        return withRefreshCookie(HttpStatus.OK, response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String token) {

        if (token != null && !token.isBlank()) {
            try {
                authService.logout(new RefreshTokenRequest(token));
            } catch (InvalidRefreshTokenException ex) {
                // Already unusable: still clear the browser's cookie.
            }
        }

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .build();
    }

    private ResponseEntity<AuthResponse> withRefreshCookie(
            HttpStatus status, AuthResponse response) {

        ResponseCookie refreshCookie
                = cookie(response.getRefreshToken(), REFRESH_TTL);

        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(response);
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Lax")
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }
}
