import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import {
  IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonSearchbar, IonSpinner, IonButton,
  IonCard, IonCardHeader, IonCardTitle, IonCardContent, IonInput, IonSelect, IonSelectOption, IonToggle
} from '@ionic/angular/standalone';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { NetworkService } from '../../core/network.service';
import { Asset, AssetRequest, Provider } from '../../core/models';
import { ASSET_ENVIRONMENTS, ASSET_TYPES } from '../../core/labels';

@Component({
  selector: 'app-assets',
  templateUrl: './assets.page.html',
  imports: [
    FormsModule, IonHeader, IonToolbar, IonTitle, IonButtons, IonMenuButton, IonContent, IonSearchbar, IonSpinner,
    IonButton, IonCard, IonCardHeader, IonCardTitle, IonCardContent, IonInput, IonSelect, IonSelectOption, IonToggle
  ]
})
export class AssetsPage implements OnInit {
  private api = inject(ApiService);
  auth = inject(AuthService);
  network = inject(NetworkService);

  assetTypes = ASSET_TYPES;
  environments = ASSET_ENVIRONMENTS;

  assets: Asset[] = [];
  filtered: Asset[] = [];
  providers: Provider[] = [];
  loading = true;
  error = '';
  searchText = '';

  // Formulario del CU2
  showForm = false;
  form: AssetRequest = this.emptyForm();
  saving = false;
  formError = '';
  formMessage = '';

  ngOnInit(): void {
    this.load();
    this.api.getProviders().subscribe({ next: data => this.providers = data });
  }

  load(): void {
    this.api.getAssets().subscribe({
      next: data => {
        this.assets = data;
        this.applySearch();
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.error = this.api.errorMessage(err);
        this.loading = false;
      }
    });
  }

  // El listado es corto, así que se busca en local por código o nombre
  search(event: Event): void {
    this.searchText = ((event.target as HTMLIonSearchbarElement).value || '').toLowerCase();
    this.applySearch();
  }

  private applySearch(): void {
    this.filtered = this.assets.filter(a =>
      a.code.toLowerCase().includes(this.searchText) || a.name.toLowerCase().includes(this.searchText));
  }

  private emptyForm(): AssetRequest {
    return { code: '', name: '', type: '', environment: '', active: true, ownerEmail: null, providerCode: null };
  }

  save(): void {
    this.formError = '';
    this.formMessage = '';
    if (!this.form.code.trim() || !this.form.name.trim() || !this.form.type || !this.form.environment) {
      this.formError = 'Fill in code, name, type and environment.';
      return;
    }
    this.saving = true;
    const body: AssetRequest = {
      ...this.form,
      code: this.form.code.trim().toUpperCase(),
      name: this.form.name.trim(),
      // Sin propietario: el backend pone al usuario que está conectado
      ownerEmail: this.form.ownerEmail ? this.form.ownerEmail.trim().toLowerCase() : null,
      providerCode: this.form.providerCode || null
    };
    this.api.createAsset(body).subscribe({
      next: created => {
        this.saving = false;
        this.formMessage = 'Asset ' + created.code + ' created.';
        this.form = this.emptyForm();
        this.load();
      },
      error: (err: HttpErrorResponse) => {
        this.saving = false;
        // 409 = ya existe un activo con ese código
        this.formError = err.status === 409 ? 'There is already an asset with that code.' : this.api.errorMessage(err);
      }
    });
  }
}
