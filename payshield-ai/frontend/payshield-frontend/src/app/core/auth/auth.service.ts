
import { Injectable, inject, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';

import { API_BASE_URL } from '../api/api.config';
import {
  AuthResponse,
  AuthenticatedUser,
  LoginRequest,
  RegisterRequest,
  RoleName
} from './auth.models';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly apiBaseUrl = inject(API_BASE_URL);

  private readonly accessTokenState = signal<string | null>(null);
  private readonly currentUserState = signal<AuthenticatedUser | null>(null);

  readonly currentUser = this.currentUserState.asReadonly();
  readonly isAuthenticated = computed(() => this.currentUserState() !== null);
  readonly accessToken = this.accessTokenState.asReadonly();

  private readonly authUrl = `${this.apiBaseUrl}/auth`;

  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.authUrl}/login`, request, {
        withCredentials: true
      })
      .pipe(tap(response => this.setSession(response)));
  }

  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.authUrl}/register`, request, {
        withCredentials: true
      })
      .pipe(tap(response => this.setSession(response)));
  }

  refreshSession(): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(
        `${this.authUrl}/refresh`,
        {},
        { withCredentials: true }
      )
      .pipe(tap(response => this.setSession(response)));
  }

  logout(): Observable<void> {
    return this.http
      .post<void>(
        `${this.authUrl}/logout`,
        {},
        { withCredentials: true }
      )
      .pipe(
        tap(() => this.clearSession())
      );
  }

  clearSession(): void {
    this.accessTokenState.set(null);
    this.currentUserState.set(null);
  }

  private setSession(response: AuthResponse): void {
    this.accessTokenState.set(response.accessToken);

    const claims = this.decodeToken(response.accessToken);

    this.currentUserState.set({
      id: claims.sub,
      email: claims.email,
      roles: claims.roles
    });
  }

  private decodeToken(token: string): {
    sub: string;
    email: string;
    roles: RoleName[];
  } {
    try {
      const payload = token.split('.')[1];

      if (!payload) {
        throw new Error('Invalid JWT token');
      }

      const base64 = payload
        .replace(/-/g, '+')
        .replace(/_/g, '/');

      const decoded = atob(base64);
      const jsonPayload = decodeURIComponent(
        Array.from(decoded)
          .map(char =>
            `%${char.charCodeAt(0).toString(16).padStart(2, '0')}`
          )
          .join('')
      );

      const claims = JSON.parse(jsonPayload);

      return {
        sub: claims.sub,
        email: claims.email,
        roles: claims.roles ?? []
      };
    } catch {
      this.clearSession();
      throw new Error('Unable to read authentication token');
    }
  }
}
