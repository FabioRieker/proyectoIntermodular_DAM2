import { AfterViewChecked, Component, ElementRef, OnDestroy, ViewChild, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Subscription, interval, switchMap } from 'rxjs';
import {
  IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonButton, IonGrid, IonRow, IonCol,
  IonCard, IonCardContent, IonCardHeader, IonCardTitle, IonSpinner, IonRefresher, IonRefresherContent, ViewWillEnter
} from '@ionic/angular/standalone';
import { Chart, registerables } from 'chart.js';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { NetworkService } from '../../core/network.service';
import { DashboardSummary } from '../../core/models';
import { SEVERITY_LABELS, SEVERITY_VALUES, STATUS_LABELS, STATUS_VALUES } from '../../core/labels';

// Chart.js necesita registrar los tipos de gráfico que se usan
Chart.register(...registerables);

// Mismos colores que las etiquetas de severidad (guía de estilo, contraste AA)
const SEVERITY_COLORS: { [key: string]: string } = {
  CRITICA: '#b91c1c', ALTA: '#c2410c', MEDIA: '#a16207', BAJA: '#15803d', NINGUNA: '#4b5563'
};
const STATUS_COLORS = ['#1e3a8a', '#a16207', '#15803d', '#4b5563'];

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.page.html',
  imports: [
    IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonButton, IonGrid, IonRow, IonCol,
    IonCard, IonCardContent, IonCardHeader, IonCardTitle, IonSpinner, IonRefresher, IonRefresherContent
  ]
})
export class DashboardPage implements ViewWillEnter, AfterViewChecked, OnDestroy {
  private api = inject(ApiService);
  auth = inject(AuthService);
  network = inject(NetworkService);

  @ViewChild('severityCanvas') severityCanvas!: ElementRef<HTMLCanvasElement>;
  @ViewChild('statusCanvas') statusCanvas!: ElementRef<HTMLCanvasElement>;

  severityLabels = SEVERITY_LABELS;
  statusLabels = STATUS_LABELS;
  severityValues = SEVERITY_VALUES;
  statusValues = STATUS_VALUES;

  summary: DashboardSummary | null = null;
  error = '';
  exportMessage = '';
  exporting = false;

  private severityChart: Chart | null = null;
  private statusChart: Chart | null = null;
  private polling: Subscription | null = null;
  // Se activa al llegar datos nuevos: los gráficos se dibujan cuando Angular ya ha creado los <canvas>
  private chartsPending = false;

  // Ionic llama a esto cada vez que se entra en la pantalla: así los números siempre están al día
  ionViewWillEnter(): void {
    this.load();
  }

  ngAfterViewChecked(): void {
    if (this.chartsPending && this.severityCanvas && this.statusCanvas) {
      this.chartsPending = false;
      this.drawCharts();
    }
  }

  ngOnDestroy(): void {
    this.destroyCharts();
    if (this.polling) {
      this.polling.unsubscribe();
    }
  }

  load(event?: CustomEvent): void {
    this.error = '';
    this.api.getDashboard().subscribe({
      next: data => {
        this.summary = data;
        this.chartsPending = true;
        if (event) (event.target as HTMLIonRefresherElement).complete();
      },
      error: (err: HttpErrorResponse) => {
        this.error = this.api.errorMessage(err);
        if (event) (event.target as HTMLIonRefresherElement).complete();
      }
    });
  }

  private drawCharts(): void {
    if (!this.summary || !this.severityCanvas || !this.statusCanvas) {
      return;
    }
    this.destroyCharts();

    // Gráfico de barras por severidad. Al pasar el ratón (o tocar en el móvil) muestra el número
    this.severityChart = new Chart(this.severityCanvas.nativeElement, {
      type: 'bar',
      data: {
        labels: this.severityValues.map(s => this.severityLabels[s]),
        datasets: [{
          label: 'Vulnerabilities',
          data: this.severityValues.map(s => this.summary!.bySeverity[s] || 0),
          backgroundColor: this.severityValues.map(s => SEVERITY_COLORS[s])
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { display: false } },
        scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
      }
    });

    // Gráfico de anillo por estado
    this.statusChart = new Chart(this.statusCanvas.nativeElement, {
      type: 'doughnut',
      data: {
        labels: this.statusValues.map(s => this.statusLabels[s]),
        datasets: [{
          data: this.statusValues.map(s => this.summary!.byStatus[s] || 0),
          backgroundColor: STATUS_COLORS
        }]
      },
      options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } } }
    });
  }

  private destroyCharts(): void {
    if (this.severityChart) this.severityChart.destroy();
    if (this.statusChart) this.statusChart.destroy();
    this.severityChart = null;
    this.statusChart = null;
  }

  // PDF: se abre una ventana con un informe limpio (números, gráficos como imagen y tablas)
  // y se lanza la impresión del navegador, donde se elige "Guardar como PDF"
  exportPdf(): void {
    if (!this.summary || !this.severityChart || !this.statusChart) {
      return;
    }
    const s = this.summary;
    let severityRows = '';
    for (const sev of this.severityValues) {
      severityRows += '<tr><td>' + this.severityLabels[sev] + '</td><td>' + (s.bySeverity[sev] || 0) + '</td></tr>';
    }
    let statusRows = '';
    for (const st of this.statusValues) {
      statusRows += '<tr><td>' + this.statusLabels[st] + '</td><td>' + (s.byStatus[st] || 0) + '</td></tr>';
    }
    const html = '<!DOCTYPE html><html lang="en"><head><meta charset="utf-8"><title>VulnFollowUp report</title>'
      + '<style>body{font-family:Roboto,Arial,sans-serif;color:#111827;margin:24px}h1{color:#1e3a8a;margin:0}'
      + '.kpis{display:flex;gap:12px;margin:16px 0}.kpi{flex:1;border:1px solid #d1d5db;border-radius:8px;padding:10px;text-align:center}'
      + '.kpi b{display:block;font-size:26px;color:#1e3a8a}.charts{display:flex;gap:16px}.charts img{width:48%;border:1px solid #d1d5db;border-radius:8px}'
      + 'table{border-collapse:collapse;width:48%;margin-top:16px;display:inline-table;margin-right:2%}'
      + 'th,td{border-bottom:1px solid #e5e7eb;padding:6px;text-align:left}th{background:#e5e7eb}</style></head><body>'
      + '<h1>VulnFollowUp · Vulnerability report</h1>'
      + '<p>Generated on ' + new Date().toLocaleString() + ' by ' + this.auth.getEmail() + '</p>'
      + '<div class="kpis"><div class="kpi"><b>' + s.total + '</b>Total</div><div class="kpi"><b>' + (s.bySeverity['CRITICA'] || 0)
      + '</b>Critical</div><div class="kpi"><b>' + s.pending + '</b>Pending</div><div class="kpi"><b>' + s.overdue + '</b>Overdue</div></div>'
      + '<div class="charts"><img alt="Vulnerabilities by severity" src="' + this.severityChart.toBase64Image() + '">'
      + '<img alt="Vulnerabilities by status" src="' + this.statusChart.toBase64Image() + '"></div>'
      + '<table><tr><th>Severity</th><th>Count</th></tr>' + severityRows + '</table>'
      + '<table><tr><th>Status</th><th>Count</th></tr>' + statusRows + '</table>'
      + '</body></html>';

    const win = window.open('', '_blank');
    if (!win) {
      this.exportMessage = 'Allow pop-ups for this page to export the PDF.';
      return;
    }
    win.document.write(html);
    win.document.close();
    // Se espera a que carguen las imágenes de los gráficos antes de imprimir
    win.onload = () => win.print();
    this.exportMessage = 'Choose "Save as PDF" in the print window.';
  }

  // CSV: el backend genera el informe de pendientes en segundo plano (202) y aquí se espera a que termine
  exportCsv(): void {
    this.exporting = true;
    this.exportMessage = 'Generating report...';
    this.api.startReport().subscribe({
      next: job => {
        this.polling = interval(1000).pipe(
          switchMap(() => this.api.getReport(job.id))
        ).subscribe({
          next: status => {
            if (status.status === 'COMPLETADO') {
              this.stopPolling();
              this.downloadCsv(job.id);
            } else if (status.status === 'FALLIDO') {
              this.stopPolling();
              this.exporting = false;
              this.exportMessage = 'The report failed: ' + (status.error || 'unknown error');
            }
          },
          error: (err: HttpErrorResponse) => {
            this.stopPolling();
            this.exporting = false;
            this.exportMessage = this.api.errorMessage(err);
          }
        });
      },
      error: (err: HttpErrorResponse) => {
        this.exporting = false;
        this.exportMessage = this.api.errorMessage(err);
      }
    });
  }

  private downloadCsv(id: string): void {
    this.api.downloadReportCsv(id).subscribe({
      next: csv => {
        // Se crea un enlace temporal para que el navegador descargue el fichero
        const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
        const link = document.createElement('a');
        link.href = URL.createObjectURL(blob);
        link.download = 'vulnfollowup-pending.csv';
        link.click();
        URL.revokeObjectURL(link.href);
        this.exporting = false;
        this.exportMessage = 'CSV downloaded.';
      },
      error: (err: HttpErrorResponse) => {
        this.exporting = false;
        this.exportMessage = this.api.errorMessage(err);
      }
    });
  }

  private stopPolling(): void {
    if (this.polling) {
      this.polling.unsubscribe();
      this.polling = null;
    }
  }
}
