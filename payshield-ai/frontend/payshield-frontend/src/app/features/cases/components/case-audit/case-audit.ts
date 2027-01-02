
import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';

import { InvestigationService } from '../../services/investigation.service';
import {
  AuditEventResponse,
  PageResponse
} from '../../models/investigation.models';

@Component({
  selector: 'app-case-audit',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './case-audit.html',
  styleUrl: './case-audit.css'
})
export class CaseAuditComponent implements OnInit {

  @Input({ required: true }) caseId!: string;

  private readonly investigationService = inject(InvestigationService);

  readonly auditEvents = signal<AuditEventResponse[]>([]);
  readonly isLoading = signal(false);
  readonly errorMessage = signal('');

  readonly currentPage = signal(0);
  readonly pageSize = 10;
  readonly totalPages = signal(0);
  readonly totalElements = signal(0);

  ngOnInit(): void {
    this.loadAuditEvents();
  }

  loadAuditEvents(): void {
    this.isLoading.set(true);
    this.errorMessage.set('');

    this.investigationService
      .getCaseAudit(this.caseId, this.currentPage(), this.pageSize)
      .subscribe({
        next: (response: PageResponse<AuditEventResponse>) => {
          this.auditEvents.set(response.content);
          this.totalPages.set(response.totalPages);
          this.totalElements.set(response.totalElements);
          this.isLoading.set(false);
        },
        error: (error) => {
          this.isLoading.set(false);

          this.errorMessage.set(
            error.status === 403
              ? 'You do not have permission to view this case audit history.'
              : error.error?.message || 'Unable to load case audit history.'
          );
        }
      });
  }

  getActionTitle(action: string): string {
    const titles: Record<string, string> = {
      CASE_CREATED: 'Case Created',
      CASE_CLAIMED: 'Case Claimed',
      CASE_RELEASED: 'Case Released',
      CASE_ESCALATED: 'Case Escalated',
      CASE_DE_ESCALATED: 'Escalation Withdrawn',
      NOTE_ADDED: 'Investigation Note Added',
      CASE_RESOLVED: 'Case Resolved',
      CASE_CLOSED: 'Case Closed',
      CASE_REOPENED: 'Case Reopened'
    };

    return titles[action] || action.replaceAll('_', ' ');
  }

  getActionDescription(action: string): string {
    const descriptions: Record<string, string> = {
      CASE_CREATED: 'A new investigation case was created from a risk alert.',
      CASE_CLAIMED: 'An analyst claimed this case for investigation.',
      CASE_RELEASED: 'The case was released for reassignment.',
      CASE_ESCALATED: 'The case was escalated for further investigation.',
      CASE_DE_ESCALATED: 'The case was moved back to regular investigation.',
      NOTE_ADDED: 'An investigation note was added to this case.',
      CASE_RESOLVED: 'The investigation was completed and the case was resolved.',
      CASE_CLOSED: 'The investigation case was closed.',
      CASE_REOPENED: 'The case was reopened for further investigation.'
    };

    return descriptions[action] || 'An activity was recorded for this case.';
  }

  getStatusTransition(event: AuditEventResponse): string | null {
    const fromStatus = event.details['fromStatus'];
    const toStatus = event.details['toStatus'];

    if (typeof fromStatus !== 'string' || typeof toStatus !== 'string') {
      return null;
    }

    return `${this.formatStatus(fromStatus)} → ${this.formatStatus(toStatus)}`;
  }

  getReason(event: AuditEventResponse): string | null {
    const reason = event.details['reason'];
    return typeof reason === 'string' && reason.trim()
      ? reason
      : null;
  }

  getOutcome(event: AuditEventResponse): string | null {
    const outcome = event.details['outcome'];

    return typeof outcome === 'string'
      ? outcome.replaceAll('_', ' ')
      : null;
  }

  getRiskScore(event: AuditEventResponse): number | null {
    const score = event.details['riskScore'];
    return typeof score === 'number' ? score : null;
  }

  getRiskCategory(event: AuditEventResponse): string | null {
    const category = event.details['riskCategory'];
    return typeof category === 'string' ? category : null;
  }

  getTriggeredRules(event: AuditEventResponse): string[] {
    const rules = event.details['triggeredRuleCodes'];

    return Array.isArray(rules)
      ? rules.filter((rule): rule is string => typeof rule === 'string')
      : [];
  }

  formatStatus(status: string): string {
    return status.replaceAll('_', ' ');
  }

  getActorLabel(event: AuditEventResponse): string {
    return event.actorType === 'SYSTEM'
      ? 'System'
      : 'User';
  }

  previousPage(): void {
    if (this.currentPage() > 0) {
      this.currentPage.update(page => page - 1);
      this.loadAuditEvents();
    }
  }

  nextPage(): void {
    if (this.currentPage() + 1 < this.totalPages()) {
      this.currentPage.update(page => page + 1);
      this.loadAuditEvents();
    }
  }
}
