
import {
  ChangeDetectionStrategy,
  Component,
  inject,
  signal
} from '@angular/core';

import { RouterLink } from '@angular/router';

import {
  FormBuilder,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';

import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize } from 'rxjs';

import { AuthService } from '../../../core/auth/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class LoginComponent {

  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly isSubmitting = signal(false);
  readonly showPassword = signal(false);
  readonly errorMessage = signal('');

  readonly loginForm = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]]
  });

  onSubmit(): void {

    if (this.loginForm.invalid || this.isSubmitting()) {
      this.loginForm.markAllAsTouched();
      return;
    }

    this.errorMessage.set('');
    this.isSubmitting.set(true);

    const { email, password } = this.loginForm.getRawValue();

    const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');

    const destination =
      returnUrl?.startsWith('/') && !returnUrl.startsWith('//')
        ? returnUrl
        : '/';

    this.authService.login({ email, password })
      .pipe(
        finalize(() => this.isSubmitting.set(false))
      )
      .subscribe({
        next: () => {
          void this.router.navigateByUrl(destination);
        },
        error: (error: HttpErrorResponse) => {
          this.handleLoginError(error);
        }
      });
  }

  togglePasswordVisibility(): void {
    this.showPassword.update(value => !value);
  }

  private handleLoginError(error: HttpErrorResponse): void {

    if (error.status === 401) {
      this.errorMessage.set('Invalid email or password');
      return;
    }

    if (error.status === 429) {
      this.errorMessage.set(
        'Too many requests, try again shortly'
      );
      return;
    }

    if (error.status === 0 || error.status >= 500) {
      this.errorMessage.set(
        'Unable to connect to the server. Please try again.'
      );
      return;
    }

    this.errorMessage.set(
      error.error?.message || 'Sign in failed. Please try again.'
    );
  }
}
