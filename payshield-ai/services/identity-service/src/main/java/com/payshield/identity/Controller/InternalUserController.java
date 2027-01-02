
package com.payshield.identity.Controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.payshield.identity.Services.UserService;
import com.payshield.identity.dto.response.UserSummaryResponse;

@RestController
@RequestMapping("/api/v1/internal/users")
public class InternalUserController {

    private static final String INTERNAL_KEY_HEADER =
            "X-Internal-Service-Key";

    private final UserService userService;
    private final String internalServiceKey;

    public InternalUserController(
            UserService userService,
            @Value("${INTERNAL_SERVICE_API_KEY:}") String internalServiceKey) {

        this.userService = userService;
        this.internalServiceKey = internalServiceKey;
    }

    @GetMapping("/{userId}/summary")
    public ResponseEntity<UserSummaryResponse> getUserSummary(
            @PathVariable UUID userId,
            @RequestHeader(
                    value = INTERNAL_KEY_HEADER,
                    required = false
            ) String providedKey) {

        if (!isValidInternalKey(providedKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return userService.getUserSummary(userId)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build()
                );
    }

    private boolean isValidInternalKey(String providedKey) {

        if (internalServiceKey == null
                || internalServiceKey.isBlank()
                || providedKey == null
                || providedKey.isBlank()) {
            return false;
        }

        return MessageDigest.isEqual(
                internalServiceKey.getBytes(StandardCharsets.UTF_8),
                providedKey.getBytes(StandardCharsets.UTF_8)
        );
    }
}
