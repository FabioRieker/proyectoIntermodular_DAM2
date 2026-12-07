import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Asset, PageResponse, Provider, ScanJob, VulnerabilityDetail, VulnerabilityFilters,
  VulnerabilityRequest, VulnerabilitySummary
} from './models';

// Todas las llamadas a la API REST del backend
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private url = environment.apiUrl;

  getVulnerabilities(filters: VulnerabilityFilters, page: number, size: number): Observable<PageResponse<VulnerabilitySummary>> {
    let params = new HttpParams().set('page', page).set('size', size);
    // Solo se envían los filtros que tienen valor
    if (filters.status) params = params.set('status', filters.status);
    if (filters.severity) params = params.set('severity', filters.severity);
    if (filters.assetCode) params = params.set('assetCode', filters.assetCode);
    if (filters.minScore != null && String(filters.minScore) !== '') params = params.set('minScore', filters.minScore);
    if (filters.maxScore != null && String(filters.maxScore) !== '') params = params.set('maxScore', filters.maxScore);
    return this.http.get<PageResponse<VulnerabilitySummary>>(this.url + '/vulnerabilities', { params });
  }

  getVulnerability(identifier: string): Observable<VulnerabilityDetail> {
    return this.http.get<VulnerabilityDetail>(this.url + '/vulnerabilities/' + encodeURIComponent(identifier));
  }

  createVulnerability(body: VulnerabilityRequest): Observable<VulnerabilityDetail> {
    return this.http.post<VulnerabilityDetail>(this.url + '/vulnerabilities', body);
  }

  getAssets(): Observable<Asset[]> {
    return this.http.get<Asset[]>(this.url + '/assets');
  }

  getProviders(): Observable<Provider[]> {
    return this.http.get<Provider[]>(this.url + '/providers');
  }

  startScan(): Observable<ScanJob> {
    return this.http.post<ScanJob>(this.url + '/scans', {});
  }

  getScan(id: string): Observable<ScanJob> {
    return this.http.get<ScanJob>(this.url + '/scans/' + id);
  }

  getScans(): Observable<ScanJob[]> {
    return this.http.get<ScanJob[]>(this.url + '/scans');
  }

  // Saca un texto legible de un error del backend ({status, error, message, path})
  errorMessage(err: HttpErrorResponse): string {
    if (err.status === 0) {
      return 'Cannot connect to the server. Is the backend running?';
    }
    if (err.status === 403) {
      return 'Your role does not have permission for this action.';
    }
    if (err.error && err.error.message) {
      return err.error.message;
    }
    return 'Unexpected error (' + err.status + ')';
  }
}
