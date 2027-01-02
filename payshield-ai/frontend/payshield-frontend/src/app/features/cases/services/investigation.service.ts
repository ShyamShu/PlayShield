
import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  AddNoteRequest,
  AnalystNoteResponse,
  AuditEventResponse,
  CaseActionRequest,
  CaseDetailResponse,
  CaseFilter,
  CaseResponse,
  CaseWorkflowResponse,
  ClaimCaseRequest,
  CloseCaseRequest,
  InvestigationDashboardResponse,
  InvestigationOutcome,
  PageResponse,
  ResolveCaseRequest
} from '../models/investigation.models';
import { API_BASE_URL } from '../../../core/api/api.config';

@Injectable({
  providedIn: 'root'
})
export class InvestigationService {

  private readonly http = inject(HttpClient);
  private readonly apiBaseUrl = inject(API_BASE_URL);
  private readonly casesUrl = `${this.apiBaseUrl}/cases`;

  // Get cases with filters and pagination
  getCases(
    filters: CaseFilter = {},
    page = 0,
    size = 20,
    sortBy = 'createdAt',
    direction: 'ASC' | 'DESC' = 'DESC'
  ): Observable<PageResponse<CaseResponse>> {

    let params = new HttpParams()
      .set('page', page)
      .set('size', size)
      .set('sortBy', sortBy)
      .set('direction', direction);

    Object.entries(filters).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        params = params.set(key, String(value));
      }
    });

    return this.http.get<PageResponse<CaseResponse>>(
      this.casesUrl,
      { params }
    );
  }

  // Get dashboard statistics
  getDashboard(): Observable<InvestigationDashboardResponse> {
    return this.http.get<InvestigationDashboardResponse>(
      `${this.casesUrl}/dashboard`
    );
  }

  // Get case details
  getCaseById(caseId: string): Observable<CaseDetailResponse> {
    return this.http.get<CaseDetailResponse>(
      `${this.casesUrl}/${caseId}`
    );
  }

  // Get case notes
  getCaseNotes(
    caseId: string,
    page = 0,
    size = 20
  ): Observable<PageResponse<AnalystNoteResponse>> {

    const params = new HttpParams()
      .set('page', page)
      .set('size', size);

    return this.http.get<PageResponse<AnalystNoteResponse>>(
      `${this.casesUrl}/${caseId}/notes`,
      { params }
    );
  }

  // Get case audit history
  getCaseAudit(
    caseId: string,
    page = 0,
    size = 20
  ): Observable<PageResponse<AuditEventResponse>> {

    const params = new HttpParams()
      .set('page', page)
      .set('size', size);

    return this.http.get<PageResponse<AuditEventResponse>>(
      `${this.casesUrl}/${caseId}/audit`,
      { params }
    );
  }

  // Claim an unassigned case
  claimCase(
    caseId: string,
    request: ClaimCaseRequest
  ): Observable<CaseWorkflowResponse> {
    return this.http.post<CaseWorkflowResponse>(
      `${this.casesUrl}/${caseId}/claim`,
      request
    );
  }

  // Release an assigned case
  releaseCase(
    caseId: string,
    request: CaseActionRequest
  ): Observable<CaseWorkflowResponse> {
    return this.http.post<CaseWorkflowResponse>(
      `${this.casesUrl}/${caseId}/release`,
      request
    );
  }

  // Escalate a case
  escalateCase(
    caseId: string,
    request: CaseActionRequest
  ): Observable<CaseWorkflowResponse> {
    return this.http.post<CaseWorkflowResponse>(
      `${this.casesUrl}/${caseId}/escalate`,
      request
    );
  }

  // De-escalate a case
  deEscalateCase(
    caseId: string,
    request: CaseActionRequest
  ): Observable<CaseWorkflowResponse> {
    return this.http.post<CaseWorkflowResponse>(
      `${this.casesUrl}/${caseId}/de-escalate`,
      request
    );
  }

  // Resolve a case
  resolveCase(
    caseId: string,
    request: ResolveCaseRequest
  ): Observable<CaseWorkflowResponse> {
    return this.http.post<CaseWorkflowResponse>(
      `${this.casesUrl}/${caseId}/resolve`,
      request
    );
  }

  // Close a resolved case
  closeCase(
    caseId: string,
    request: CloseCaseRequest
  ): Observable<CaseWorkflowResponse> {
    return this.http.post<CaseWorkflowResponse>(
      `${this.casesUrl}/${caseId}/close`,
      request
    );
  }

  // Reopen a case
  reopenCase(
    caseId: string,
    request: CaseActionRequest
  ): Observable<CaseWorkflowResponse> {
    return this.http.post<CaseWorkflowResponse>(
      `${this.casesUrl}/${caseId}/reopen`,
      request
    );
  }

  // Add an analyst note
  addCaseNote(
    caseId: string,
    request: AddNoteRequest
  ): Observable<AnalystNoteResponse> {
    return this.http.post<AnalystNoteResponse>(
      `${this.casesUrl}/${caseId}/notes`,
      request
    );
  }
}
