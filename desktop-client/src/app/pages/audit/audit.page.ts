import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Subscription, interval, switchMap } from 'rxjs';
import {
  IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonButton, IonCard,
  IonCardHeader, IonCardTitle, IonCardContent, IonSpinner
} from '@ionic/angular/standalone';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { NetworkService } from '../../core/network.service';
import { ScanJob } from '../../core/models';

@Component({
  selector: 'app-audit',
  templateUrl: './audit.page.html',
  imports: [
    DatePipe, IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonButton, IonCard,
    IonCardHeader, IonCardTitle, IonCardContent, IonSpinner
  ]
})
export class AuditPage implements OnInit, OnDestroy {
  private api = inject(ApiService);
  auth = inject(AuthService);
  network = inject(NetworkService);

  current: ScanJob | null = null;
  history: ScanJob[] = [];
  error = '';
  private polling: Subscription | null = null;

  // Traducción de los estados del análisis
  statusLabels: { [key: string]: string } = { EN_CURSO: 'Running', COMPLETADO: 'Completed', FALLIDO: 'Failed' };

  ngOnInit(): void {
    this.loadHistory();
  }

  ngOnDestroy(): void {
    // Muy importante: parar la consulta periódica al salir de la pantalla
    this.stopPolling();
  }

  loadHistory(): void {
    this.api.getScans().subscribe({
      next: data => this.history = data,
      error: (err: HttpErrorResponse) => this.error = this.api.errorMessage(err)
    });
  }

  launch(): void {
    this.error = '';
    // El servidor responde 202: el análisis se ejecuta en segundo plano (ExecutorService + ProcessBuilder)
    this.api.startScan().subscribe({
      next: job => {
        this.current = job;
        this.startPolling(job.id);
      },
      error: (err: HttpErrorResponse) => {
        // 409 = ya hay un análisis en curso
        this.error = this.api.errorMessage(err);
      }
    });
  }

  // Pregunta el estado cada 3 segundos hasta que el análisis termina
  private startPolling(id: string): void {
    this.stopPolling();
    this.polling = interval(3000).pipe(
      switchMap(() => this.api.getScan(id))
    ).subscribe({
      next: job => {
        this.current = job;
        if (job.status !== 'EN_CURSO') {
          this.stopPolling();
          this.loadHistory();
        }
      },
      error: (err: HttpErrorResponse) => {
        this.error = this.api.errorMessage(err);
        this.stopPolling();
      }
    });
  }

  private stopPolling(): void {
    if (this.polling) {
      this.polling.unsubscribe();
      this.polling = null;
    }
  }

  // Convierte el resumen {CRITICAL: 2, HIGH: 5} en una lista para pintarla
  summaryEntries(job: ScanJob): { key: string, value: number }[] {
    if (!job.summary) {
      return [];
    }
    return Object.keys(job.summary).map(key => ({ key, value: job.summary![key] }));
  }
}
