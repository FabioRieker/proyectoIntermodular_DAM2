import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { LoginResponse } from './models';

// Guarda el token y el rol del usuario en localStorage para no perder la sesión al recargar
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  login(email: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(environment.apiUrl + '/auth/login', { email, password }).pipe(
      tap(res => {
        localStorage.setItem('token', res.token);
        localStorage.setItem('role', res.role);
        localStorage.setItem('email', email);
        // Momento en el que caduca el token (expiresIn viene en segundos)
        localStorage.setItem('expiresAt', String(Date.now() + res.expiresIn * 1000));
      })
    );
  }

  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('role');
    localStorage.removeItem('email');
    localStorage.removeItem('expiresAt');
    this.router.navigateByUrl('/login');
  }

  getToken(): string | null {
    return localStorage.getItem('token');
  }

  getRole(): string {
    return localStorage.getItem('role') || '';
  }

  getEmail(): string {
    return localStorage.getItem('email') || '';
  }

  isLoggedIn(): boolean {
    const expiresAt = Number(localStorage.getItem('expiresAt') || 0);
    return this.getToken() !== null && Date.now() < expiresAt;
  }

  // ADMIN y ANALYST pueden dar de alta y lanzar auditorías; VIEWER solo consulta
  canEdit(): boolean {
    return this.getRole() === 'ADMIN' || this.getRole() === 'ANALYST';
  }
}
