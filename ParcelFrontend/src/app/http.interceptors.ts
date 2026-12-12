import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { API_BASE_URL } from './api.service';
import { AuthService } from './auth.service';

/** A saját API-ra menő kérésekre ráteszi a Bearer tokent (más originre soha). */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const base = inject(API_BASE_URL);
  const token = inject(AuthService).token();
  if (!token || !request.url.startsWith(base)) {
    return next(request);
  }
  return next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
};

/**
 * 401-es válasznál (lejárt vagy visszavont token, letiltott fiók) kiléptet és a
 * bejelentkezésre irányít. A bejelentkezési kérés 401-e (hibás jelszó) kivétel.
 */
export const unauthorizedInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  return next(request).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401 && !request.url.endsWith('/auth/login')) {
        auth.sessionExpired();
      }
      return throwError(() => error);
    }),
  );
};
