
export type CaseStatus =
  | 'OPEN'
  | 'IN_REVIEW'
  | 'ESCALATED'
  | 'RESOLVED'
  | 'CLOSED';

export type RiskCategory =
  | 'LOW'
  | 'MEDIUM'
  | 'HIGH'
  | 'CRITICAL';

export type InvestigationOutcome =
  | 'SUSPICIOUS_ACTIVITY'
  | 'FALSE_POSITIVE'
  | 'INCONCLUSIVE'
  | 'OTHER';

export type ActorType = 'USER' | 'SYSTEM';

export type CaseSortField =
  | 'createdAt'
  | 'updatedAt'
  | 'status'
  | 'alert.riskScore'
  | 'alert.riskCategory';

// Request DTOs

export interface ClaimCaseRequest {
  expectedVersion: number;
}

export interface CaseActionRequest {
  expectedVersion: number;
  reason: string;
}

export interface ResolveCaseRequest {
  expectedVersion: number;
  outcome: InvestigationOutcome;
  rationale: string;
}

export interface CloseCaseRequest {
  expectedVersion: number;
}

export interface AddNoteRequest {
  expectedVersion: number;
  text: string;
}

// Filters

export interface CaseFilter {
  status?: CaseStatus;
  category?: RiskCategory;
  customerRef?: string;
  assignedTo?: string;
  mine?: boolean;
  unassigned?: boolean;
  from?: string;
  to?: string;
}

// Case responses

export interface CaseResponse {
  id: string;
  alertId: string;
  transactionId: string;
  customerRef: string;
  riskScore: number;
  riskCategory: RiskCategory;
  status: CaseStatus;
  assignedTo: string | null;
  assignedAnalyst: AssignedAnalystResponse | null;
  version: number;
  createdAt: string;
  updatedAt: string;
  resolvedAt: string | null;
  closedAt: string | null;
}

export interface CaseWorkflowResponse {
  id: string;
  transactionId: string;
  alertId: string;
  customerRef: string;
  riskScore: number;
  riskCategory: RiskCategory;
  status: CaseStatus;
  outcome: InvestigationOutcome | null;
  assignedTo: string | null;
  assignedAnalyst: AssignedAnalystResponse | null;
  version: number;
  createdAt: string;
  updatedAt: string;
  resolvedAt: string | null;
  closedAt: string | null;
}
export interface CaseDetailResponse {
  id: string;
  status: CaseStatus;
  outcome: InvestigationOutcome | null;
  assignedTo: string | null;
  assignedAnalyst: AssignedAnalystResponse | null;
  version: number;
  createdAt: string;
  updatedAt: string;
  resolvedAt: string | null;
  closedAt: string | null;
  alert: AlertEvidenceResponse;
}

// Notes

export interface AnalystNoteResponse {
  id: string;
  caseId: string;
  authorId: string;
  body: string;
  createdAt: string;
}

// Audit history

export interface AuditEventResponse {
  id: string;
  caseId: string;
  actorId: string | null;
  actorType: ActorType;
  action: string;
  details: Record<string, unknown>;
  correlationId: string;
  occurredAt: string;
}

// Dashboard

export interface StatusCountResponse {
  status: CaseStatus;
  count: number;
}

export interface CategoryCountResponse {
  category: RiskCategory;
  count: number;
}

export interface InvestigationDashboardResponse {
  casesByStatus: StatusCountResponse[];
  activeCasesByCategory: CategoryCountResponse[];
  unassignedOpenCases: number;
  myActiveCases: number;
}

// Pagination

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

// API errors

export interface InvestigationApiError {
  timestamp?: string;
  status: number;
  error?: string;
  code?: string;
  message?: string;
  path?: string;
  traceId?: string;
  fieldErrors?: FieldValidationError[];
  validationErrors?: Record<string, string>;
}

export interface FieldValidationError {
  field: string;
  message: string;
}


// Alert Evidence

export interface TransactionSnapshot {
  amount: string;
  channel: string;
  currency: string;
  deviceRef: string;
  occurredAt: string;
  merchantRef: string;
  paymentStatus: string;
  transactionType: string;
}

export interface TriggeredRuleEvidence {
  ruleCode: string;
  windowEnd: string;
  comparison: string;
  customerRef: string;
  windowStart: string;
  minimumCount: number;
  transactionId: string;
  windowMinutes: number;
  observedTransactionCount: number;
  currentTransactionIncluded: boolean;
}

export interface TriggeredRuleResponse {
  points: number;
  evidence: TriggeredRuleEvidence;
  ruleCode: string;
  severity: string;
}

export interface AlertEvidenceResponse {
  id: string;
  transactionId: string;
  riskResultId: string;
  sourceEventId: string;
  customerRef: string;
  riskScore: number;
  riskCategory: RiskCategory;
  rulesetVersion: number;
  transactionSnapshot: TransactionSnapshot;
  triggeredRules: TriggeredRuleResponse[];
  limitations: unknown[];
  evaluatedAt: string;
  correlationId: string;
  createdAt: string;
}

export interface AssignedAnalystResponse {
  id: string;
  displayName: string;
}
