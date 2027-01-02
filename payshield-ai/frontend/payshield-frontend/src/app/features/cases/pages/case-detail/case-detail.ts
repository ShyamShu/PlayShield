
import {
  Component,
  OnInit,
  computed,
  inject,
  signal
} from '@angular/core';

import { ActivatedRoute, Router } from '@angular/router';

import {
  DatePipe,
  JsonPipe,
  NgClass
} from '@angular/common';

import { InvestigationService } from '../../services/investigation.service';

import { CaseDetailResponse } from '../../models/investigation.models';

import { CaseNotesComponent } from '../../components/case-notes/case-notes';
import { CaseAuditComponent } from '../../components/case-audit/case-audit';
import { CaseActionsComponent } from '../../components/case-actions/case-actions';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../../../core/auth/auth.service';

@Component({
  selector: 'app-case-detail',
  standalone: true,
  imports: [
    DatePipe,
    NgClass,
    JsonPipe,
    CaseNotesComponent,
    CaseAuditComponent,
    CaseActionsComponent,
    FormsModule
  ],
  templateUrl: './case-detail.html',
  styleUrl: './case-detail.css',
})
export class CaseDetailComponent implements OnInit {

  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly investigationService = inject(InvestigationService);

  readonly caseDetails = signal<CaseDetailResponse | null>(null);

  readonly isLoading = signal(false);
  readonly errorMessage = signal('');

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

  private readonly authService = inject(AuthService);

  readonly currentUser = this.authService.currentUser;

  readonly isAnalyst = computed(() =>
    this.currentUser()?.roles?.includes('ANALYST') ?? false
  );

  readonly isAssignedAnalyst = computed(() => {
    const item = this.caseDetails();

    return !!item &&
      this.isAnalyst() &&
      item.assignedTo === this.currentUser()?.id;
  });

  refreshCase(): void {
    if (this.caseId) {
      this.loadCaseDetails(this.caseId);
    }
  }

  goBack(): void {
    this.router.navigate(['/cases']);
  }
}
