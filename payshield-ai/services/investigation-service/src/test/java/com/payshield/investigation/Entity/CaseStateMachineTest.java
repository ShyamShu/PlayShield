
package com.payshield.investigation.Entity;

import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.payshield.investigation.Enums.CaseOutcome;
import com.payshield.investigation.Enums.CaseStatus;
import com.payshield.investigation.Exceptions.casefile.InvalidCaseStateException;

class CaseStateMachineTest {

    private static final String ANALYST_NAME = "Rahul Sharma";
    private static final String ANOTHER_ANALYST_NAME = "Amit Verma";

    private CaseStateMachine stateMachine;

    private InvestigationCase investigationCase;

    private UUID analystId;

    private UUID anotherAnalystId;

    @BeforeEach
    void setUp() {

        stateMachine = new CaseStateMachine();

        analystId = UUID.randomUUID();
        anotherAnalystId = UUID.randomUUID();

        // Alert is only needed for constructing the case.
        // These tests do not persist entities.
        investigationCase = new InvestigationCase(null);
    }

    // =========================================================
    // 1. LEGAL TRANSITIONS
    // =========================================================

    @Test
    void shouldClaimOpenCase() {

        stateMachine.claim(
                investigationCase,
                analystId,
                ANALYST_NAME
        );

        assertEquals(CaseStatus.IN_REVIEW, investigationCase.getStatus());
        assertEquals(analystId, investigationCase.getAssignedTo());
        assertEquals(ANALYST_NAME, investigationCase.getAssignedToName());
    }

    @Test
    void shouldReleaseCase() {

        stateMachine.claim(
                investigationCase,
                analystId,
                ANALYST_NAME
        );

        stateMachine.release(investigationCase);

        assertEquals(CaseStatus.OPEN, investigationCase.getStatus());
        assertNull(investigationCase.getAssignedTo());
        assertNull(investigationCase.getAssignedToName());
    }

    @Test
    void shouldEscalateCase() {

        stateMachine.claim(
                investigationCase,
                analystId,
                ANALYST_NAME
        );

        stateMachine.escalate(investigationCase);

        assertEquals(CaseStatus.ESCALATED, investigationCase.getStatus());
        assertEquals(analystId, investigationCase.getAssignedTo());
        assertEquals(ANALYST_NAME, investigationCase.getAssignedToName());
    }

    @Test
    void shouldDeEscalateCase() {

        stateMachine.claim(
                investigationCase,
                analystId,
                ANALYST_NAME
        );

        stateMachine.escalate(investigationCase);

        stateMachine.deEscalate(investigationCase);

        assertEquals(CaseStatus.IN_REVIEW, investigationCase.getStatus());
        assertEquals(ANALYST_NAME, investigationCase.getAssignedToName());
    }

    @Test
    void shouldResolveCase() {

        stateMachine.claim(
                investigationCase,
                analystId,
                ANALYST_NAME
        );

        stateMachine.resolve(
                investigationCase,
                CaseOutcome.SUSPICIOUS_ACTIVITY
        );

        assertEquals(CaseStatus.RESOLVED, investigationCase.getStatus());
        assertEquals(
                CaseOutcome.SUSPICIOUS_ACTIVITY,
                investigationCase.getOutcome()
        );
        assertNotNull(investigationCase.getResolvedAt());
        assertEquals(ANALYST_NAME, investigationCase.getAssignedToName());
    }

    @Test
    void shouldResolveEscalatedCase() {

        stateMachine.claim(
                investigationCase,
                analystId,
                ANALYST_NAME
        );

        stateMachine.escalate(investigationCase);

        stateMachine.resolve(
                investigationCase,
                CaseOutcome.FALSE_POSITIVE
        );

        assertEquals(CaseStatus.RESOLVED, investigationCase.getStatus());
        assertEquals(ANALYST_NAME, investigationCase.getAssignedToName());
    }

    @Test
    void shouldCloseResolvedCase() {

        stateMachine.claim(
                investigationCase,
                analystId,
                ANALYST_NAME
        );

        stateMachine.resolve(
                investigationCase,
                CaseOutcome.SUSPICIOUS_ACTIVITY
        );

        stateMachine.close(investigationCase);

        assertEquals(CaseStatus.CLOSED, investigationCase.getStatus());
        assertEquals(
                CaseOutcome.SUSPICIOUS_ACTIVITY,
                investigationCase.getOutcome()
        );
        assertNotNull(investigationCase.getClosedAt());
        assertEquals(ANALYST_NAME, investigationCase.getAssignedToName());
    }

    @Test
    void shouldReopenResolvedCaseAndClearResolutionData() {

        stateMachine.claim(
                investigationCase,
                analystId,
                ANALYST_NAME
        );

        stateMachine.resolve(
                investigationCase,
                CaseOutcome.SUSPICIOUS_ACTIVITY
        );

        stateMachine.reopen(investigationCase);

        assertEquals(CaseStatus.IN_REVIEW, investigationCase.getStatus());
        assertNull(investigationCase.getOutcome());
        assertNull(investigationCase.getResolvedAt());
        assertNull(investigationCase.getClosedAt());
        assertEquals(analystId, investigationCase.getAssignedTo());
        assertEquals(ANALYST_NAME, investigationCase.getAssignedToName());
    }

    // =========================================================
    // 2. ILLEGAL TRANSITIONS
    // =========================================================

    @ParameterizedTest
    @MethodSource("illegalTransitions")
    void shouldRejectIllegalTransitions(
            CaseStatus initialStatus,
            String action) {

        prepareCase(initialStatus);

        assertThrows(
                InvalidCaseStateException.class,
                () -> performAction(action)
        );
    }

    static Stream<Arguments> illegalTransitions() {

        return Stream.of(

                // OPEN
                Arguments.of(CaseStatus.OPEN, "RELEASE"),
                Arguments.of(CaseStatus.OPEN, "ESCALATE"),
                Arguments.of(CaseStatus.OPEN, "DE_ESCALATE"),
                Arguments.of(CaseStatus.OPEN, "RESOLVE"),
                Arguments.of(CaseStatus.OPEN, "CLOSE"),
                Arguments.of(CaseStatus.OPEN, "REOPEN"),

                // IN_REVIEW
                Arguments.of(CaseStatus.IN_REVIEW, "CLAIM"),
                Arguments.of(CaseStatus.IN_REVIEW, "DE_ESCALATE"),
                Arguments.of(CaseStatus.IN_REVIEW, "CLOSE"),
                Arguments.of(CaseStatus.IN_REVIEW, "REOPEN"),

                // ESCALATED
                Arguments.of(CaseStatus.ESCALATED, "CLAIM"),
                Arguments.of(CaseStatus.ESCALATED, "ESCALATE"),
                Arguments.of(CaseStatus.ESCALATED, "CLOSE"),
                Arguments.of(CaseStatus.ESCALATED, "REOPEN"),

                // RESOLVED
                Arguments.of(CaseStatus.RESOLVED, "CLAIM"),
                Arguments.of(CaseStatus.RESOLVED, "RELEASE"),
                Arguments.of(CaseStatus.RESOLVED, "ESCALATE"),
                Arguments.of(CaseStatus.RESOLVED, "DE_ESCALATE"),
                Arguments.of(CaseStatus.RESOLVED, "RESOLVE"),

                // CLOSED
                Arguments.of(CaseStatus.CLOSED, "CLAIM"),
                Arguments.of(CaseStatus.CLOSED, "RELEASE"),
                Arguments.of(CaseStatus.CLOSED, "ESCALATE"),
                Arguments.of(CaseStatus.CLOSED, "DE_ESCALATE"),
                Arguments.of(CaseStatus.CLOSED, "RESOLVE"),
                Arguments.of(CaseStatus.CLOSED, "CLOSE"),
                Arguments.of(CaseStatus.CLOSED, "REOPEN")
        );
    }

    // =========================================================
    // 3. SPECIAL VALIDATION TESTS
    // =========================================================

    @Test
    void shouldRejectClaimWhenAlreadyAssigned() {

        stateMachine.claim(
                investigationCase,
                analystId,
                ANALYST_NAME
        );

        assertThrows(
                InvalidCaseStateException.class,
                () -> stateMachine.claim(
                        investigationCase,
                        anotherAnalystId,
                        ANOTHER_ANALYST_NAME
                )
        );

        assertEquals(analystId, investigationCase.getAssignedTo());
        assertEquals(ANALYST_NAME, investigationCase.getAssignedToName());
    }

    @Test
    void shouldRejectClaimWithNullAnalystName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> stateMachine.claim(
                        investigationCase,
                        analystId,
                        null
                )
        );
    }

    @Test
    void shouldRejectClaimWithBlankAnalystName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> stateMachine.claim(
                        investigationCase,
                        analystId,
                        "   "
                )
        );
    }

    @Test
    void shouldRejectResolveWithoutOutcome() {

        stateMachine.claim(
                investigationCase,
                analystId,
                ANALYST_NAME
        );

        assertThrows(
                NullPointerException.class,
                () -> stateMachine.resolve(investigationCase, null)
        );
    }

    // =========================================================
    // 4. HELPER METHODS
    // =========================================================

    private void prepareCase(CaseStatus status) {

        if (status == CaseStatus.OPEN) {
            return;
        }

        stateMachine.claim(
                investigationCase,
                analystId,
                ANALYST_NAME
        );

        if (status == CaseStatus.IN_REVIEW) {
            return;
        }

        if (status == CaseStatus.ESCALATED) {
            stateMachine.escalate(investigationCase);
            return;
        }

        stateMachine.resolve(
                investigationCase,
                CaseOutcome.INCONCLUSIVE
        );

        if (status == CaseStatus.CLOSED) {
            stateMachine.close(investigationCase);
        }
    }

    private void performAction(String action) {

        switch (action) {

            case "CLAIM" ->
                    stateMachine.claim(
                            investigationCase,
                            analystId,
                            ANALYST_NAME
                    );

            case "RELEASE" ->
                    stateMachine.release(investigationCase);

            case "ESCALATE" ->
                    stateMachine.escalate(investigationCase);

            case "DE_ESCALATE" ->
                    stateMachine.deEscalate(investigationCase);

            case "RESOLVE" ->
                    stateMachine.resolve(
                            investigationCase,
                            CaseOutcome.OTHER
                    );

            case "CLOSE" ->
                    stateMachine.close(investigationCase);

            case "REOPEN" ->
                    stateMachine.reopen(investigationCase);

            default ->
                    throw new IllegalArgumentException(
                            "Unknown action: " + action
                    );
        }
    }
}
