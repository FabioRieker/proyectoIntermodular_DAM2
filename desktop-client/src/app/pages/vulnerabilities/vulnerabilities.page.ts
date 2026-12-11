import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import {
  IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonButton, IonSelect,
  IonSelectOption, IonInput, IonGrid, IonRow, IonCol, IonSpinner
} from '@ionic/angular/standalone';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { NetworkService } from '../../core/network.service';
import { Asset, VulnerabilityFilters, VulnerabilitySummary } from '../../core/models';
import { SEVERITY_LABELS, SEVERITY_VALUES, STATUS_LABELS, STATUS_VALUES } from '../../core/labels';

@Component({
  selector: 'app-vulnerabilities',
  templateUrl: './vulnerabilities.page.html',
  imports: [
    FormsModule, RouterLink, IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonButton,
    IonSelect, IonSelectOption, IonInput, IonGrid, IonRow, IonCol, IonSpinner
  ]
})
export class VulnerabilitiesPage implements OnInit {
  private api = inject(ApiService);
  auth = inject(AuthService);
  network = inject(NetworkService);

  // En el móvil los filtros empiezan plegados
  showFilters = false;

  statusLabels = STATUS_LABELS;
  severityLabels = SEVERITY_LABELS;
  statusValues = STATUS_VALUES;
  severityValues = SEVERITY_VALUES;

  vulnerabilities: VulnerabilitySummary[] = [];
  assets: Asset[] = [];
  filters: VulnerabilityFilters = { status: '', severity: '', assetCode: '', minScore: null, maxScore: null };

  // Paginación: el backend empieza a contar las páginas en 0
  page = 0;
  size = 10;
  totalPages = 0;
  totalElements = 0;

  loading = false;
  error = '';

  ngOnInit(): void {
    // Los activos se cargan para el desplegable del filtro
    this.api.getAssets().subscribe({ next: data => this.assets = data });
    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = '';
    this.api.getVulnerabilities(this.filters, this.page, this.size).subscribe({
      next: res => {
        this.vulnerabilities = res.content;
        this.totalPages = res.totalPages;
        this.totalElements = res.totalElements;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.error = this.api.errorMessage(err);
        this.loading = false;
      }
    });
  }

  // Al cambiar un filtro se vuelve a la primera página
  search(): void {
    this.page = 0;
    this.load();
  }

  clearFilters(): void {
    this.filters = { status: '', severity: '', assetCode: '', minScore: null, maxScore: null };
    this.search();
  }

  previousPage(): void {
    if (this.page > 0) {
      this.page--;
      this.load();
    }
  }

  nextPage(): void {
    if (this.page < this.totalPages - 1) {
      this.page++;
      this.load();
    }
  }
}
