
package com.payshield.identity.dto.response;

import java.util.UUID;

public class UserSummaryResponse {

    private UUID id;
    private String displayName;

    public UserSummaryResponse() {
    }

    public UserSummaryResponse(UUID id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public UUID getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }
}
