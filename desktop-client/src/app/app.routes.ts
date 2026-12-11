import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  { path: 'login', loadComponent: () => import('./pages/login/login.page').then(m => m.LoginPage) },
  // El resto de pantallas solo se pueden abrir con sesión iniciada
  {
    path: 'dashboard', canActivate: [authGuard],
    loadComponent: () => import('./pages/dashboard/dashboard.page').then(m => m.DashboardPage)
  },
  {
    path: 'vulnerabilities', canActivate: [authGuard],
    loadComponent: () => import('./pages/vulnerabilities/vulnerabilities.page').then(m => m.VulnerabilitiesPage)
  },
  {
    // Va antes que :identifier para que "new" no se tome como un identificador
    path: 'vulnerabilities/new', canActivate: [authGuard],
    loadComponent: () => import('./pages/vulnerability-new/vulnerability-new.page').then(m => m.VulnerabilityNewPage)
  },
  {
    path: 'vulnerabilities/:identifier', canActivate: [authGuard],
    loadComponent: () => import('./pages/vulnerability-detail/vulnerability-detail.page').then(m => m.VulnerabilityDetailPage)
  },
  {
    path: 'assets', canActivate: [authGuard],
    loadComponent: () => import('./pages/assets/assets.page').then(m => m.AssetsPage)
  },
  {
    path: 'providers', canActivate: [authGuard],
    loadComponent: () => import('./pages/providers/providers.page').then(m => m.ProvidersPage)
  },
  {
    path: 'audit', canActivate: [authGuard],
    loadComponent: () => import('./pages/audit/audit.page').then(m => m.AuditPage)
  },
  { path: '**', redirectTo: 'dashboard' }
];
