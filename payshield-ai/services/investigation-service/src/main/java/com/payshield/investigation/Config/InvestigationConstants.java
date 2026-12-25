
package com.payshield.investigation.Config;

import java.util.List;

import com.payshield.investigation.Enums.CaseStatus;

public final class InvestigationConstants {

    private InvestigationConstants() {}

    public static final List<CaseStatus> ACTIVE_CASE_STATUSES =
            List.of(
                    CaseStatus.OPEN,
                    CaseStatus.IN_REVIEW,
                    CaseStatus.ESCALATED
            );
}
