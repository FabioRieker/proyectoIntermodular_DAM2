import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Observable, catchError, of, tap, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Asset, AssetRequest, Assignee, DashboardSummary, PageResponse, Provider, RemediationEvent, RemediationRequest,
  ReportJob, ScanJob, VulnerabilityDetail, VulnerabilityFilters, VulnerabilityRequest, VulnerabilitySummary
} from './models';
import { NetworkService } from './network.service';

// Todas las llamadas a la API REST del backend
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private network = inject(NetworkService);
  private url = environment.apiUrl;

  getVulnerabilities(filters: VulnerabilityFilters, page: number, size: number): Observable<PageResponse<VulnerabilitySummary>> {
    let params = new HttpParams().set('page', page).set('size', size);
    // Solo se envían los filtros que tienen valor
    if (filters.status) params = params.set('status', filters.status);
    if (filters.severity) params = params.set('severity', filters.severity);
    if (filters.assetCode) params = params.set('assetCode', filters.assetCode);
    if (filters.minScore != null && String(filters.minScore) !== '') params = params.set('minScore', filters.minScore);
    if (filters.maxScore != null && String(filters.maxScore) !== '') params = params.set('maxScore', filters.maxScore);
    const request = this.http.get<PageResponse<VulnerabilitySummary>>(this.url + '/vulnerabilities', { params });
    // Cada combinación de filtros y página se guarda aparte
    return this.withCache('vulns?' + params.toString(), request);
  }

  getVulnerability(identifier: string): Observable<VulnerabilityDetail> {
    const request = this.http.get<VulnerabilityDetail>(this.url + '/vulnerabilities/' + encodeURIComponent(identifier));
    return this.withCache('vuln:' + identifier, request);
  }

  createVulnerability(body: VulnerabilityRequest): Observable<VulnerabilityDetail> {
    return this.http.post<VulnerabilityDetail>(this.url + '/vulnerabilities', body);
  }

  // CU4: cambiar estado, responsable, fecha objetivo y evidencia
  updateRemediation(identifier: string, body: RemediationRequest): Observable<VulnerabilityDetail> {
    return this.http.patch<VulnerabilityDetail>(this.url + '/vulnerabilities/' + encodeURIComponent(identifier) + '/status', body);
  }

  getEvents(identifier: string): Observable<RemediationEvent[]> {
    const request = this.http.get<RemediationEvent[]>(this.url + '/vulnerabilities/' + encodeURIComponent(identifier) + '/events');
    return this.withCache('events:' + identifier, request);
  }

  getAssignees(): Observable<Assignee[]> {
    return this.http.get<Assignee[]>(this.url + '/users/assignees');
  }

  getAssets(): Observable<Asset[]> {
    return this.withCache('assets', this.http.get<Asset[]>(this.url + '/assets'));
  }

  // CU2: alta de activo
  createAsset(body: AssetRequest): Observable<Asset> {
    return this.http.post<Asset>(this.url + '/assets', body);
  }

  getProviders(): Observable<Provider[]> {
    return this.withCache('providers', this.http.get<Provider[]>(this.url + '/providers'));
  }

  getDashboard(): Observable<DashboardSummary> {
    return this.withCache('dashboard', this.http.get<DashboardSummary>(this.url + '/dashboard/summary'));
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

  // Informe de pendientes: se genera en segundo plano y luego se descarga
  startReport(): Observable<ReportJob> {
    return this.http.post<ReportJob>(this.url + '/reports', {});
  }

  getReport(id: string): Observable<ReportJob> {
    return this.http.get<ReportJob>(this.url + '/reports/' + id);
  }

  // Se pide como texto (y no con un enlace) para que el interceptor añada el token
  downloadReportCsv(id: string): Observable<string> {
    return this.http.get(this.url + '/reports/' + id + '/csv', { responseType: 'text' });
  }

  // Saca un texto legible de un error del backend ({status, error, message, path})
  errorMessage(err: HttpErrorResponse): string {
    if (err.status === 0) {
      return 'Cannot connect to the server. You are offline or the backend is not running.';
    }
    if (err.status === 403) {
      return 'Your role does not have permission for this action.';
    }
    if (err.status === 409) {
      return 'Someone else has changed this record. Reload the page and try again.';
    }
    if (err.error && err.error.message) {
      return err.error.message;
    }
    return 'Unexpected error (' + err.status + ')';
  }

  // Caché sin conexión: cada respuesta buena se guarda en localStorage.
  // Si no hay conexión (status 0), se devuelve la última copia guardada y se avisa al NetworkService.
  private withCache<T>(key: string, request: Observable<T>): Observable<T> {
    const storageKey = 'cache:' + key;
    return request.pipe(
      tap(data => {
        try {
          localStorage.setItem(storageKey, JSON.stringify(data));
        } catch {
          // Si el almacenamiento está lleno no pasa nada: solo se pierde la copia
        }
        this.network.setUsingCache(false);
      }),
      catchError((err: HttpErrorResponse) => {
        const saved = localStorage.getItem(storageKey);
        if (err.status === 0 && saved) {
          this.network.setUsingCache(true);
          return of(JSON.parse(saved) as T);
        }
        return throwError(() => err);
      })
    );
  }
}
