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
  assetCodes: string[];
  assessments: Assessment[];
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
