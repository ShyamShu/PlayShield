
import {
  Component,
  EventEmitter,
  Input,
  Output,
  computed,
  inject,
  signal
} from '@angular/core';

import { FormsModule } from '@angular/forms';

import { AuthService } from '../../../../core/auth/auth.service';
import { InvestigationService } from '../../services/investigation.service';

import {
  CaseDetailResponse,
  CaseWorkflowResponse,
  InvestigationOutcome,
  CaseActionRequest,
  ClaimCaseRequest,
  ResolveCaseRequest,
  CloseCaseRequest,
  
} from '../../models/investigation.models';

import { Observable } from 'rxjs';
import { NgClass } from '@angular/common';

@Component({
  selector: 'app-case-actions',
  standalone: true,
  imports: [FormsModule, NgClass],
  templateUrl: './case-actions.html',
  styleUrl: './case-actions.css'
})
export class CaseActionsComponent {

  private readonly investigationService = inject(InvestigationService);
  private readonly authService = inject(AuthService);

  @Input({ required: true })
  caseDetails!: CaseDetailResponse;

  @Output()
  caseUpdated = new EventEmitter<void>();

  readonly currentUser = this.authService.currentUser;

  readonly isActionLoading = signal(false);
  readonly activeAction = signal<string | null>(null);

  readonly actionReason = signal('');
  readonly resolutionRationale = signal('');

  readonly selectedOutcome =
    signal<InvestigationOutcome>('SUSPICIOUS_ACTIVITY');

  readonly actionError = signal('');
  readonly actionSuccess = signal('');

  readonly outcomes: InvestigationOutcome[] = [
    'SUSPICIOUS_ACTIVITY',
    'FALSE_POSITIVE',
    'INCONCLUSIVE',
    'OTHER'
  ];

  readonly isAdmin = computed(() =>
    this.currentUser()?.roles?.includes('ADMIN') ?? false
  );

  readonly isAnalyst = computed(() =>
    this.currentUser()?.roles?.includes('ANALYST') ?? false
  );

  readonly isAssignedAnalyst = computed(() =>
    this.isAnalyst() &&
    !!this.caseDetails?.assignedTo &&
    this.caseDetails.assignedTo === this.currentUser()?.id
  );

  readonly canClaim = computed(() =>
    this.isAnalyst() &&
    this.caseDetails?.status === 'OPEN' &&
    !this.caseDetails?.assignedTo
  );

  readonly canRelease = computed(() =>
    (this.isAdmin() || this.isAssignedAnalyst()) &&
    ['IN_REVIEW', 'ESCALATED'].includes(this.caseDetails?.status)
  );

  readonly canEscalate = computed(() =>
    this.isAssignedAnalyst() &&
    this.caseDetails?.status === 'IN_REVIEW'
  );

  readonly canDeEscalate = computed(() =>
    this.isAssignedAnalyst() &&
    this.caseDetails?.status === 'ESCALATED'
  );

  readonly canResolve = computed(() =>
    this.isAssignedAnalyst() &&
    ['IN_REVIEW', 'ESCALATED'].includes(this.caseDetails?.status)
  );

  readonly canClose = computed(() =>
    this.isAssignedAnalyst() &&
    this.caseDetails?.status === 'RESOLVED'
  );

  readonly canReopen = computed(() =>
    this.isAssignedAnalyst() &&
    this.caseDetails?.status === 'RESOLVED'
  );

  openAction(action: string): void {
    this.activeAction.set(action);
    this.actionReason.set('');
    this.resolutionRationale.set('');
    this.selectedOutcome.set('SUSPICIOUS_ACTIVITY');
    this.actionError.set('');
    this.actionSuccess.set('');
  }

  cancelAction(): void {
    this.activeAction.set(null);
    this.actionReason.set('');
    this.resolutionRationale.set('');
    this.actionError.set('');
  }

  submitAction(): void {
    const action = this.activeAction();

    if (!action || this.isActionLoading()) {
      return;
    }

    const reason = this.actionReason().trim();

    if (
      ['release', 'escalate', 'deEscalate', 'reopen'].includes(action)
    ) {
      if (!reason) {
        this.actionError.set('Please provide a reason.');
        return;
      }

      if (reason.length > 500) {
        this.actionError.set('Reason cannot exceed 500 characters.');
        return;
      }
    }

    if (action === 'resolve') {
      const rationale = this.resolutionRationale().trim();

      if (!rationale) {
        this.actionError.set('Please provide an investigation rationale.');
        return;
      }

      if (rationale.length > 500) {
        this.actionError.set('Rationale cannot exceed 500 characters.');
        return;
      }

      this.resolveCase(rationale);
      return;
    }

    const version = this.caseDetails.version;

    switch (action) {
      case 'claim':
        this.claimCase(version);
        break;

      case 'release':
        this.releaseCase(version, reason);
        break;

      case 'escalate':
        this.escalateCase(version, reason);
        break;

      case 'deEscalate':
        this.deEscalateCase(version, reason);
        break;

      case 'close':
        this.closeCase(version);
        break;

      case 'reopen':
        this.reopenCase(version, reason);
        break;
    }
  }

  private claimCase(version: number): void {
    const request: ClaimCaseRequest = {
      expectedVersion: version
    };

    this.executeAction(
      this.investigationService.claimCase(this.caseDetails.id, request),
      'Case claimed successfully.'
    );
  }

  private releaseCase(version: number, reason: string): void {
    const request: CaseActionRequest = {
      expectedVersion: version,
      reason
    };

    this.executeAction(
      this.investigationService.releaseCase(this.caseDetails.id, request),
      'Case released successfully.'
    );
  }

  private escalateCase(version: number, reason: string): void {
    const request: CaseActionRequest = {
      expectedVersion: version,
      reason
    };

    this.executeAction(
      this.investigationService.escalateCase(this.caseDetails.id, request),
      'Case escalated successfully.'
    );
  }

  private deEscalateCase(version: number, reason: string): void {
    const request: CaseActionRequest = {
      expectedVersion: version,
      reason
    };

    this.executeAction(
      this.investigationService.deEscalateCase(this.caseDetails.id, request),
      'Case de-escalated successfully.'
    );
  }

  private resolveCase(rationale: string): void {
    const request: ResolveCaseRequest = {
      expectedVersion: this.caseDetails.version,
      outcome: this.selectedOutcome(),
      rationale
    };

    this.executeAction(
      this.investigationService.resolveCase(this.caseDetails.id, request),
      'Case resolved successfully.'
    );
  }

  private closeCase(version: number): void {
    const request: CloseCaseRequest = {
      expectedVersion: version
    };

    this.executeAction(
      this.investigationService.closeCase(this.caseDetails.id, request),
      'Case closed successfully.'
    );
  }

  private reopenCase(version: number, reason: string): void {
    const request: CaseActionRequest = {
      expectedVersion: version,
      reason
    };

    this.executeAction(
      this.investigationService.reopenCase(this.caseDetails.id, request),
      'Case reopened successfully.'
    );
  }

  private executeAction(
    request: Observable<CaseWorkflowResponse>,
    successMessage: string
  ): void {
    this.isActionLoading.set(true);
    this.actionError.set('');
    this.actionSuccess.set('');

    request.subscribe({
      next: () => {
        this.isActionLoading.set(false);
        this.activeAction.set(null);
        this.actionSuccess.set(successMessage);
        this.caseUpdated.emit();
      },

      error: (error) => {
        this.isActionLoading.set(false);

        if (error.status === 409) {
          this.actionError.set(
            'This case was updated by another user. Refreshing the latest case details...'
          );
          this.caseUpdated.emit();
          return;
        }

        this.actionError.set(
          error.error?.message ||
          error.error?.detail ||
          'Unable to perform this action. Please try again.'
        );
      }
    });
  }

  formatStatus(value: string): string {
    return value
      .replaceAll('_', ' ')
      .toLowerCase()
      .replace(/\b\w/g, char => char.toUpperCase());
  }

  getStatusClass(status: string): string {
    return status.toLowerCase().replaceAll('_', '-');
  }

  onReasonChange(value: string): void {
    this.actionReason.set(value);
    this.actionError.set('');
  }

  onRationaleChange(value: string): void {
    this.resolutionRationale.set(value);
    this.actionError.set('');
  }
}
