import {
  HttpErrorResponse,
  HttpInterceptorFn,
} from '@angular/common/http';

import { inject } from '@angular/core';
import { Router } from '@angular/router';

import {
  Observable,
  catchError,
  finalize,
  shareReplay,
  switchMap,
  throwError,
} from 'rxjs';

import { AuthService } from '../auth/auth.service';
import { AuthResponse } from '../auth/auth.models';

let refreshRequest$: Observable<AuthResponse> | null = null;

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      const isAuthEndpoint =
        req.url.includes('/auth/login') ||
        req.url.includes('/auth/register') ||
        req.url.includes('/auth/refresh') ||
        req.url.includes('/auth/logout');

      // Never attempt token refresh for authentication endpoints.
      if (error.status === 401 && isAuthEndpoint) {
        return throwError(() => error);
      }

      if (error.status === 401) {
        if (!refreshRequest$) {
          refreshRequest$ = authService.refreshSession().pipe(
            shareReplay({
              bufferSize: 1,
              refCount: false,
            }),
            finalize(() => {
              refreshRequest$ = null;
            })
          );
        }

        return refreshRequest$.pipe(
          switchMap((response) => {
            const retryRequest = req.clone({
              setHeaders: {
                Authorization: `Bearer ${response.accessToken}`,
              },
            });

            return next(retryRequest);
          }),

          catchError((refreshError) => {
            authService.clearSession();

            void router.navigate(['/login'], {
              queryParams: {
                sessionExpired: 'true',
              },
            });

            return throwError(() => refreshError);
          })
        );
      }

      if (error.status === 403) {
        console.error('Access denied: insufficient permissions.');
      }

      if (error.status === 0) {
        console.error('Unable to connect to PayShield backend.');
      }

      return throwError(() => error);
    })
  );
};