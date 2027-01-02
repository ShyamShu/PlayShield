
package com.payshield.investigation.Services;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.payshield.investigation.DTO.Response.IdentityUserSummaryResponse;

@Service
public class IdentityServiceClient {

    private final RestClient restClient;
    private final String internalApiKey;

    public IdentityServiceClient(
            @Value("${identity.service.base-url}") String baseUrl,
            @Value("${identity.service.internal-api-key}") String internalApiKey) {

        this.restClient = RestClient.create(baseUrl);
        this.internalApiKey = internalApiKey;
    }

    public IdentityUserSummaryResponse getUserSummary(UUID userId) {

        try {

            IdentityUserSummaryResponse response = restClient.get()
                    .uri("/api/v1/internal/users/{userId}/summary", userId)
                    .header("X-Internal-Service-Key", internalApiKey)
                    .retrieve()
                    .body(IdentityUserSummaryResponse.class);

            if (response == null
                    || response.id() == null
                    || response.displayName() == null
                    || response.displayName().isBlank()
                    || !userId.equals(response.id())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Identity Service returned an invalid analyst profile"
                );
            }

            return response;

        } catch (RestClientResponseException ex) {

            HttpStatus status = switch (ex.getStatusCode().value()) {
                case 401 -> HttpStatus.UNAUTHORIZED;
                case 404 -> HttpStatus.NOT_FOUND;
                default -> HttpStatus.SERVICE_UNAVAILABLE;
            };

            throw new ResponseStatusException(
                    status,
                    "Identity Service could not retrieve analyst details",
                    ex
            );

        } catch (ResponseStatusException ex) {
            throw ex;

        } catch (RestClientException ex) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to connect to Identity Service",
                    ex
            );
        }
    }
}
