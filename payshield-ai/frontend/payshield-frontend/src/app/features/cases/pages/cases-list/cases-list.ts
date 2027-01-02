
import {
  Component,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { DatePipe, DecimalPipe, NgClass } from '@angular/common';


import { AuthService } from '../../../../core/auth/auth.service';

import { InvestigationService } from '../../services/investigation.service';

import {
  CaseFilter,
  CaseResponse,
  CaseSortField,
  CaseStatus,
  RiskCategory,
  InvestigationDashboardResponse,
} from '../../models/investigation.models';
import { Router } from '@angular/router';

@Component({
  selector: 'app-cases-list',
  standalone: true,
  imports: [
    DatePipe,
    DecimalPipe,
    NgClass
  ],
  templateUrl: './cases-list.html',
  styleUrl: './cases-list.css',
})
export class CasesListComponent implements OnInit {

  private readonly investigationService = inject(InvestigationService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly currentUser = this.authService.currentUser;

  readonly isAdmin = computed(() =>
    this.currentUser()?.roles.includes('ADMIN') ?? false
  );

  readonly isAnalyst = computed(() =>
    this.currentUser()?.roles.includes('ANALYST') ?? false
  );

  readonly isAuditor = computed(() =>
    this.currentUser()?.roles.includes('AUDITOR') ?? false
  );

  // Cases data
  readonly cases = signal<CaseResponse[]>([]);
  readonly dashboard = signal<InvestigationDashboardResponse | null>(null);

  readonly isLoading = signal(false);
  readonly isDashboardLoading = signal(false);
  readonly errorMessage = signal('');
  readonly dashboardError = signal('');

  // Pagination
  readonly currentPage = signal(0);
  readonly pageSize = signal(20);
  readonly totalPages = signal(0);
  readonly totalElements = signal(0);

  // Filters
  readonly customerRef = signal('');
  readonly status = signal<CaseStatus | ''>('');
  readonly category = signal<RiskCategory | ''>('');
  readonly assignedTo = signal('');
  readonly mine = signal(false);
  readonly unassigned = signal(false);
  readonly fromDate = signal('');
  readonly toDate = signal('');

  // Sorting
  readonly sortBy = signal<CaseSortField>('createdAt');
  readonly direction = signal<'ASC' | 'DESC'>('DESC');

  readonly caseStatuses: CaseStatus[] = [
    'OPEN',
    'IN_REVIEW',
    'ESCALATED',
    'RESOLVED',
    'CLOSED'
  ];

  readonly riskCategories: RiskCategory[] = [
    'LOW',
    'MEDIUM',
    'HIGH',
    'CRITICAL'
  ];

  ngOnInit(): void {
    this.loadDashboard();
    this.loadCases();
  }

  // Load dashboard statistics
  loadDashboard(): void {
    this.isDashboardLoading.set(true);
    this.dashboardError.set('');

    this.investigationService.getDashboard().subscribe({
      next: (response) => {
        this.dashboard.set(response);
        this.isDashboardLoading.set(false);
      },
      error: (error) => {
        console.error('Unable to load investigation dashboard:', error);

        this.dashboardError.set(
          error.error?.message ||
          'Unable to load dashboard statistics.'
        );

        this.isDashboardLoading.set(false);
      }
    });
  }

  // Load cases with filters and pagination
  loadCases(): void {
    this.isLoading.set(true);
    this.errorMessage.set('');

    const from = this.fromDate();
    const to = this.toDate();

    if (from && to && from > to) {
      this.errorMessage.set(
        'From date cannot be later than To date.'
      );
      this.isLoading.set(false);
      return;
    }

    if (this.mine() && this.unassigned()) {
      this.errorMessage.set(
        'My cases and unassigned cases cannot be selected together.'
      );
      this.isLoading.set(false);
      return;
    }

    if (this.assignedTo().trim() && this.unassigned()) {
      this.errorMessage.set(
        'Assigned analyst and unassigned filters cannot be used together.'
      );
      this.isLoading.set(false);
      return;
    }

    const filters: CaseFilter = {
      customerRef: this.customerRef().trim() || undefined,
      status: this.status() || undefined,
      category: this.category() || undefined,
      assignedTo: this.assignedTo().trim() || undefined,
      mine: this.mine() || undefined,
      unassigned: this.unassigned() || undefined,

      from: from
        ? this.toStartOfDayInstant(from)
        : undefined,

      to: to
        ? this.toEndOfDayInstant(to)
        : undefined,
    };

    this.investigationService
      .getCases(
        filters,
        this.currentPage(),
        this.pageSize(),
        this.sortBy(),
        this.direction()
      )
      .subscribe({
        next: (response) => {
          this.cases.set(response.content);
          this.totalPages.set(response.totalPages);
          this.totalElements.set(response.totalElements);
          this.isLoading.set(false);
        },
        error: (error) => {
          console.error('Unable to load cases:', error);

          this.errorMessage.set(
            error.error?.message ||
            'Unable to load cases. Please try again.'
          );

          this.isLoading.set(false);
        }
      });
  }

  // Apply filters
  applyFilters(): void {
    this.currentPage.set(0);
    this.loadCases();
  }

  // Clear all filters
  clearFilters(): void {
    this.customerRef.set('');
    this.status.set('');
    this.category.set('');
    this.assignedTo.set('');
    this.mine.set(false);
    this.unassigned.set(false);
    this.fromDate.set('');
    this.toDate.set('');

    this.currentPage.set(0);
    this.loadCases();
  }

  // Pagination
  previousPage(): void {
    if (this.currentPage() > 0) {
      this.currentPage.update(page => page - 1);
      this.loadCases();
    }
  }

  nextPage(): void {
    if (this.currentPage() + 1 < this.totalPages()) {
      this.currentPage.update(page => page + 1);
      this.loadCases();
    }
  }

  // Sorting
  changeSorting(field: CaseSortField): void {
    if (this.sortBy() === field) {
      this.direction.update(value =>
        value === 'ASC' ? 'DESC' : 'ASC'
      );
    } else {
      this.sortBy.set(field);
      this.direction.set('DESC');
    }

    this.currentPage.set(0);
    this.loadCases();
  }

  // Status styling
  getStatusClass(status: CaseStatus): string {
    switch (status) {
      case 'OPEN':
        return 'status-open';
      case 'IN_REVIEW':
        return 'status-in-review';
      case 'ESCALATED':
        return 'status-escalated';
      case 'RESOLVED':
        return 'status-resolved';
      case 'CLOSED':
        return 'status-closed';
      default:
        return '';
    }
  }

  // Risk category styling
  getRiskClass(category: RiskCategory): string {
    switch (category) {
      case 'LOW':
        return 'risk-low';
      case 'MEDIUM':
        return 'risk-medium';
      case 'HIGH':
        return 'risk-high';
      case 'CRITICAL':
        return 'risk-critical';
      default:
        return '';
    }
  }

  // Dashboard count helper


  getStatusCount(status: CaseStatus): number {
    const counts = this.dashboard()?.casesByStatus;

    if (!Array.isArray(counts)) {
      return 0;
    }

    return counts.find(
      item => item.status === status
    )?.count ?? 0;
  }





  getCategoryCount(category: RiskCategory): number {
    const counts = this.dashboard()?.activeCasesByCategory;

    if (!Array.isArray(counts)) {
      return 0;
    }

    return counts.find(
      item => item.category === category
    )?.count ?? 0;
  }



  // Date conversion
  private toStartOfDayInstant(date: string): string {
    const [year, month, day] = date.split('-').map(Number);

    return new Date(
      year,
      month - 1,
      day,
      0, 0, 0, 0
    ).toISOString();
  }

  private toEndOfDayInstant(date: string): string {
    const [year, month, day] = date.split('-').map(Number);

    return new Date(
      year,
      month - 1,
      day + 1,
      0, 0, 0, -1
    ).toISOString();
  }

  openCaseDetails(caseId: string): void {
    this.router.navigate(['/cases', caseId]);
  }
}
