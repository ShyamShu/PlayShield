
import {
  Component,
  OnInit,
  inject,
  signal,
  computed
} from '@angular/core';

import { ActivatedRoute, Router } from '@angular/router';

import {
  DatePipe,
  DecimalPipe,
  JsonPipe,
  NgClass
} from '@angular/common';

import { Observable } from 'rxjs';

import { AuthService } from '../../../../core/auth/auth.service';

import { InvestigationService } from '../../services/investigation.service';

import {
  CaseDetailResponse,
  InvestigationOutcome,
  CaseWorkflowResponse,
  CaseActionRequest,
  ClaimCaseRequest,
  ResolveCaseRequest,
  CloseCaseRequest
} from '../../models/investigation.models';

@Component({
  selector: 'app-case-detail',
  standalone: true,
  imports: [DatePipe, DecimalPipe, NgClass, JsonPipe],
  templateUrl: './case-detail.html',
  styleUrl: './case-detail.css',
})
export class CaseDetailComponent implements OnInit {

  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  private readonly investigationService = inject(InvestigationService);
  private readonly authService = inject(AuthService);

  readonly caseDetails = signal<CaseDetailResponse | null>(null);

  readonly isLoading = signal(false);
  readonly isActionLoading = signal(false);

  readonly errorMessage = signal('');
  readonly actionError = signal('');
  readonly actionSuccess = signal('');

  readonly currentUser = this.authService.currentUser;

  readonly isAdmin = computed(() =>
    this.currentUser()?.roles?.includes('ADMIN') ?? false
  );

  readonly isAnalyst = computed(() =>
    this.currentUser()?.roles?.includes('ANALYST') ?? false
  );

  readonly isAuditor = computed(() =>
    this.currentUser()?.roles?.includes('AUDITOR') ?? false
  );

  readonly isAssignedAnalyst = computed(() => {
    const item = this.caseDetails();

    return !!item &&
      this.isAnalyst() &&
      item.assignedTo === this.currentUser()?.id;
  });

  readonly canClaim = computed(() => {
    const item = this.caseDetails();

    return !!item &&
      this.isAnalyst() &&
      item.status === 'OPEN' &&
      item.assignedTo === null;
  });

  readonly canRelease = computed(() => {
    const item = this.caseDetails();

    return !!item &&
      (this.isAdmin() || this.isAssignedAnalyst()) &&
      ['IN_REVIEW', 'ESCALATED'].includes(item.status);
  });

  readonly canEscalate = computed(() => {
    const item = this.caseDetails();

    return !!item &&
      this.isAssignedAnalyst() &&
      item.status === 'IN_REVIEW';
  });

  readonly canDeEscalate = computed(() => {
    const item = this.caseDetails();

    return !!item &&
      this.isAssignedAnalyst() &&
      item.status === 'ESCALATED';
  });

  readonly canResolve = computed(() => {
    const item = this.caseDetails();

    return !!item &&
      this.isAssignedAnalyst() &&
      ['IN_REVIEW', 'ESCALATED'].includes(item.status);
  });

  readonly canClose = computed(() => {
    const item = this.caseDetails();

    return !!item &&
      this.isAssignedAnalyst() &&
      item.status === 'RESOLVED';
  });

  readonly canReopen = computed(() => {
    const item = this.caseDetails();

    return !!item &&
      this.isAssignedAnalyst() &&
      item.status === 'RESOLVED';
  });

  readonly investigationOutcomes: InvestigationOutcome[] = [
    'SUSPICIOUS_ACTIVITY',
    'FALSE_POSITIVE',
    'INCONCLUSIVE',
    'OTHER'
  ];

  private caseId = '';

  ngOnInit(): void {
    const caseId = this.route.snapshot.paramMap.get('caseId');

    if (!caseId) {
      this.errorMessage.set('Invalid case ID.');
      return;
    }

    this.caseId = caseId;
    this.loadCaseDetails(caseId);
  }

  loadCaseDetails(caseId: string): void {
    this.isLoading.set(true);
    this.errorMessage.set('');

    this.investigationService.getCaseById(caseId).subscribe({
      next: (response) => {
        this.caseDetails.set(response);
        this.isLoading.set(false);
      },
      error: (error) => {
        this.errorMessage.set(
          error.error?.message || 'Unable to load case details.'
        );
        this.isLoading.set(false);
      }
    });
  }

  // Claim an unassigned case

  claimCase(): void {
    const item = this.caseDetails();

    if (!item || !this.canClaim()) return;

    const request: ClaimCaseRequest = {
      expectedVersion: item.version
    };

    this.executeWorkflowAction(
      this.investigationService.claimCase(item.id, request),
      'Case successfully claimed.'
    );
  }

  // Release an assigned case

  releaseCase(reason: string): void {
    const item = this.caseDetails();

    if (!item || !this.canRelease()) return;

    const request: CaseActionRequest = {
      expectedVersion: item.version,
      reason
    };

    this.executeWorkflowAction(
      this.investigationService.releaseCase(item.id, request),
      'Case successfully released.'
    );
  }

  // Escalate a case

  escalateCase(reason: string): void {
    const item = this.caseDetails();

    if (!item || !this.canEscalate()) return;

    const request: CaseActionRequest = {
      expectedVersion: item.version,
      reason
    };

    this.executeWorkflowAction(
      this.investigationService.escalateCase(item.id, request),
      'Case successfully escalated.'
    );
  }

  // De-escalate a case

  deEscalateCase(reason: string): void {
    const item = this.caseDetails();

    if (!item || !this.canDeEscalate()) return;

    const request: CaseActionRequest = {
      expectedVersion: item.version,
      reason
    };

    this.executeWorkflowAction(
      this.investigationService.deEscalateCase(item.id, request),
      'Case successfully de-escalated.'
    );
  }

  // Resolve a case

  resolveCase(
    outcome: InvestigationOutcome,
    rationale: string
  ): void {
    const item = this.caseDetails();

    if (!item || !this.canResolve()) return;

    const request: ResolveCaseRequest = {
      expectedVersion: item.version,
      outcome,
      rationale
    };

    this.executeWorkflowAction(
      this.investigationService.resolveCase(item.id, request),
      'Case successfully resolved.'
    );
  }

  // Close a resolved case

  closeCase(): void {
    const item = this.caseDetails();

    if (!item || !this.canClose()) return;

    const request: CloseCaseRequest = {
      expectedVersion: item.version
    };

    this.executeWorkflowAction(
      this.investigationService.closeCase(item.id, request),
      'Case successfully closed.'
    );
  }

  // Reopen a resolved case

  reopenCase(reason: string): void {
    const item = this.caseDetails();

    if (!item || !this.canReopen()) return;

    const request: CaseActionRequest = {
      expectedVersion: item.version,
      reason
    };

    this.executeWorkflowAction(
      this.investigationService.reopenCase(item.id, request),
      'Case successfully reopened.'
    );
  }

  // Common workflow execution and error handling

  private executeWorkflowAction(
    request: Observable<CaseWorkflowResponse>,
    successMessage: string
  ): void {

    if (this.isActionLoading()) return;

    this.isActionLoading.set(true);
    this.actionError.set('');
    this.actionSuccess.set('');

    request.subscribe({
      next: () => {
        this.actionSuccess.set(successMessage);
        this.isActionLoading.set(false);

        this.loadCaseDetails(this.caseId);
      },

      error: (error) => {
        this.isActionLoading.set(false);

        if (error.status === 409) {
          this.actionError.set(
            'This case was modified by another user. Refresh the case and try again.'
          );

          this.loadCaseDetails(this.caseId);
          return;
        }

        this.actionError.set(
          error.error?.message ||
          'Unable to perform the requested workflow action.'
        );
      }
    });
  }

  refreshCase(): void {
    if (this.caseId) {
      this.loadCaseDetails(this.caseId);
    }
  }

  goBack(): void {
    this.router.navigate(['/cases']);
  }
}
