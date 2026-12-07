import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

// Añade "Authorization: Bearer <token>" a cada petición.
// Si el servidor responde 401 (token caducado o no válido) se cierra la sesión.
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.getToken();

  if (token) {
    req = req.clone({ setHeaders: { Authorization: 'Bearer ' + token } });
  }

  return next(req).pipe(
    catchError((err: HttpErrorResponse) => {
      // En el login un 401 significa credenciales malas, eso lo gestiona la pantalla de login
      if (err.status === 401 && !req.url.endsWith('/auth/login')) {
        auth.logout();
      }
      return throwError(() => err);
    })
  );
};
