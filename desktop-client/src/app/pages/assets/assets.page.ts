import { Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import {
  IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonSearchbar, IonSpinner
} from '@ionic/angular/standalone';
import { ApiService } from '../../core/api.service';
import { Asset } from '../../core/models';

@Component({
  selector: 'app-assets',
  templateUrl: './assets.page.html',
  imports: [IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonSearchbar, IonSpinner]
})
export class AssetsPage implements OnInit {
  private api = inject(ApiService);

  assets: Asset[] = [];
  filtered: Asset[] = [];
  loading = true;
  error = '';

  ngOnInit(): void {
    this.api.getAssets().subscribe({
      next: data => {
        this.assets = data;
        this.filtered = data;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.error = this.api.errorMessage(err);
        this.loading = false;
      }
    });
  }

  // El backend no filtra activos, así que se busca en local por código o nombre
  search(event: Event): void {
    const text = ((event.target as HTMLIonSearchbarElement).value || '').toLowerCase();
    this.filtered = this.assets.filter(a =>
      a.code.toLowerCase().includes(text) || a.name.toLowerCase().includes(text));
  }
}
