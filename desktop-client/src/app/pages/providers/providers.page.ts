import { Component, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonSpinner
} from '@ionic/angular/standalone';
import { ApiService } from '../../core/api.service';
import { Provider } from '../../core/models';

@Component({
  selector: 'app-providers',
  templateUrl: './providers.page.html',
  imports: [DatePipe, IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonSpinner]
})
export class ProvidersPage implements OnInit {
  private api = inject(ApiService);

  providers: Provider[] = [];
  loading = true;
  error = '';

  // Traducción de la criticidad que guarda el backend
  criticalityLabels: { [key: string]: string } = { ALTA: 'High', MEDIA: 'Medium', BAJA: 'Low' };

  ngOnInit(): void {
    this.api.getProviders().subscribe({
      next: data => {
        this.providers = data;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.error = this.api.errorMessage(err);
        this.loading = false;
      }
    });
  }
}
