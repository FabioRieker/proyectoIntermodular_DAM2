import { Injectable, NgZone, inject } from '@angular/core';

// Sabe si hay conexión y si la pantalla está mostrando datos guardados (modo sin conexión)
@Injectable({ providedIn: 'root' })
export class NetworkService {
  private zone = inject(NgZone);

  online = navigator.onLine;
  usingCache = false;

  constructor() {
    // El navegador (y el WebView de Android) avisan cuando se pierde o vuelve la conexión
    window.addEventListener('online', () => this.zone.run(() => this.online = true));
    window.addEventListener('offline', () => this.zone.run(() => this.online = false));
  }

  setUsingCache(value: boolean): void {
    this.usingCache = value;
  }

  // Se muestra el aviso si no hay red o si los datos vienen de la caché
  showOfflineBanner(): boolean {
    return !this.online || this.usingCache;
  }
}
