
package com.payshield.investigation.Repository;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.payshield.investigation.Entity.OutboxEvent;

public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, UUID> {

    @Modifying
    @Query(value = """
            UPDATE outbox_events
            SET published_at = :publishedAt,
                claim_token = NULL,
                claimed_until = NULL,
                last_error = NULL
            WHERE id = :eventId
              AND claim_token = :claimToken
              AND published_at IS NULL
            """, nativeQuery = true)
    int markPublished(
            @Param("eventId") UUID eventId,
            @Param("claimToken") UUID claimToken,
            @Param("publishedAt") Instant publishedAt
    );

    @Modifying
    @Query(value = """
            UPDATE outbox_events
            SET attempts = attempts + 1,
                next_attempt_at = :nextAttemptAt,
                last_error = LEFT(:lastError, 2000),
                claim_token = NULL,
                claimed_until = NULL
            WHERE id = :eventId
              AND claim_token = :claimToken
              AND published_at IS NULL
            """, nativeQuery = true)
    int recordFailure(
            @Param("eventId") UUID eventId,
            @Param("claimToken") UUID claimToken,
            @Param("nextAttemptAt") Instant nextAttemptAt,
            @Param("lastError") String lastError
    );
}
