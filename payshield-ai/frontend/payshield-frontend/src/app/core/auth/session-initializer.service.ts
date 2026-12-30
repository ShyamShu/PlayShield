import { Injectable, inject, signal } from '@angular/core';
import { firstValueFrom, of } from 'rxjs';
import { catchError, map, timeout } from 'rxjs/operators';

import { AuthService } from './auth.service';

@Injectable({
  providedIn: 'root',
})
export class SessionInitializerService {
  private readonly authService = inject(AuthService);

  private readonly initializedState = signal(false);

  readonly initialized = this.initializedState.asReadonly();

  private initializationPromise: Promise<void> | null = null;

  initialize(): Promise<void> {
    if (this.initializationPromise) {
      return this.initializationPromise;
    }

    this.initializationPromise = firstValueFrom(
      this.authService.refreshSession().pipe(
        timeout({ first: 5000 }),
        map(() => undefined),
        catchError((error) => {
          console.warn(
            'Session restoration unavailable. Continuing as guest.',
            error
          );

          this.authService.clearSession();

          return of(undefined);
        })
      )
    ).then(() => {
      this.initializedState.set(true);
    });

    return this.initializationPromise;
  }
}