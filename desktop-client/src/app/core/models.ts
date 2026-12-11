// Tipos de datos que devuelve el backend (mismos nombres que los DTO de Java)

export interface LoginResponse {
  token: string;
  role: string;
  expiresIn: number;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface VulnerabilitySummary {
  id: number;
  identifier: string;
  title: string;
  status: string;
  assigneeId: number | null;
  baseScore: number | null;
  severity: string | null;
}

export interface Assessment {
  cvssVersion: string;
  vector: string;
  baseScore: number;
  severity: string;
  assessedAt: string;
  assessorEmail: string;
}

export interface VulnerabilityDetail {
  identifier: string;
  title: string;
  description: string;
  detectedOn: string;
  status: string;
  assigneeEmail: string | null;
  dueDate: string | null;
  version: number; // hay que devolverla al modificar el caso (control de concurrencia)
  assetCodes: string[];
  assessments: Assessment[];
}

// Cambio de estado (CU4). Lo que vaya a null no se modifica
export interface RemediationRequest {
  version: number;
  status: string | null;
  assigneeEmail: string | null;
  dueDate: string | null;
  comment: string | null;
  evidence: string | null;
}

export interface RemediationEvent {
  occurredAt: string;
  actorEmail: string;
  previousStatus: string;
  newStatus: string;
  comment: string | null;
  evidence: string | null;
}

export interface Assignee {
  id: number;
  email: string;
  role: string;
}

export interface VulnerabilityRequest {
  identifier: string;
  title: string;
  description: string;
  detectedOn: string;
  assetCodes: string[];
  cvssVersion: string;
  cvssVector: string;
  baseScore: number;
}

export interface Asset {
  code: string;
  name: string;
  type: string;
  environment: string;
  active: boolean;
  ownerEmail: string;
  providerCode: string | null;
}

// Alta de activo (CU2)
export interface AssetRequest {
  code: string;
  name: string;
  type: string;
  environment: string;
  active: boolean;
  ownerEmail: string | null;
  providerCode: string | null;
}

export interface Provider {
  code: string;
  name: string;
  service: string;
  criticality: string;
  contractRef: string;
  reviewDate: string;
  contact: string;
}

export interface Finding {
  id: string;
  packageName: string;
  installedVersion: string;
  fixedVersion: string | null;
  severity: string;
}

export interface ScanJob {
  id: string;
  requestedBy: string;
  createdAt: string;
  status: string; // EN_CURSO, COMPLETADO o FALLIDO
  finishedAt: string | null;
  summary: { [severity: string]: number } | null;
  findings: Finding[] | null;
  error: string | null;
}

// Filtros del listado de vulnerabilidades (todos opcionales)
export interface VulnerabilityFilters {
  status?: string;
  severity?: string;
  assetCode?: string;
  minScore?: number | null;
  maxScore?: number | null;
}

// Números del dashboard (GET /api/dashboard/summary)
export interface DashboardSummary {
  total: number;
  pending: number; // ABIERTA + PENDIENTE_DE_REMEDIACION
  overdue: number; // pendientes con la fecha objetivo vencida
  bySeverity: { [severity: string]: number };
  byStatus: { [status: string]: number };
}

// Informe de pendientes que se genera en segundo plano (POST /api/reports)
export interface ReportJob {
  id: string;
  requestedBy: string;
  createdAt: string;
  status: string; // EN_CURSO, COMPLETADO o FALLIDO
  finishedAt: string | null;
  error: string | null;
}
