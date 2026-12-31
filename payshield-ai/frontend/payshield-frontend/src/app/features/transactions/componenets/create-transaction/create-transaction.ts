
import {
  ChangeDetectionStrategy,
  Component,
  EventEmitter,
  Output,
  inject,
  signal
} from '@angular/core';

import {
  FormBuilder,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';

import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';
import { TransactionService } from '../../services/transaction.service';
import { CreateTransactionRequest } from '../../models/transaction.models';


@Component({
  selector: 'app-create-transaction',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './create-transaction.html',
  styleUrl: './create-transaction.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CreateTransactionComponent {

  private readonly fb = inject(FormBuilder);
  private readonly transactionService = inject(TransactionService);

  @Output() readonly transactionCreated = new EventEmitter<void>();
  @Output() readonly cancelled = new EventEmitter<void>();

  readonly isSubmitting = signal(false);
  readonly errorMessage = signal('');
  readonly successMessage = signal('');

  readonly transactionForm = this.fb.nonNullable.group({

    customerRef: ['', [
      Validators.required,
      Validators.maxLength(64)
    ]],

    merchantRef: ['', [
      Validators.required,
      Validators.maxLength(64)
    ]],

    amount: [0, [
      Validators.required,
      Validators.min(0.01)
    ]],

    currency: ['INR', [
      Validators.required,
      Validators.pattern(/^[A-Z]{3}$/)
    ]],

    transactionType: ['PURCHASE', [
      Validators.required
    ]],

    paymentStatus: ['AUTHORIZED', [
      Validators.required
    ]],

    channel: ['ONLINE', [
      Validators.required
    ]],

    deviceRef: ['', [
      Validators.maxLength(128)
    ]],

    description: ['', [
      Validators.maxLength(500)
    ]],

    occurredAt: [
      this.getCurrentDateTime(),
      Validators.required
    ]

  });

  onSubmit(): void {

    if (this.transactionForm.invalid || this.isSubmitting()) {
      this.transactionForm.markAllAsTouched();
      return;
    }

    this.errorMessage.set('');
    this.successMessage.set('');
    this.isSubmitting.set(true);

    const formValue = this.transactionForm.getRawValue();

    const request: CreateTransactionRequest = {
      ...formValue,
      customerRef: formValue.customerRef.trim(),
      merchantRef: formValue.merchantRef.trim(),
      currency: formValue.currency.trim().toUpperCase(),
      transactionType: formValue.transactionType as CreateTransactionRequest['transactionType'],
      paymentStatus: formValue.paymentStatus as CreateTransactionRequest['paymentStatus'],
      channel: formValue.channel as CreateTransactionRequest['channel'],
      deviceRef: formValue.deviceRef.trim() || undefined,
      description: formValue.description.trim() || undefined,
      occurredAt: new Date(formValue.occurredAt).toISOString()
    };

    const idempotencyKey = crypto.randomUUID();

    this.transactionService.createTransaction(
      request,
      idempotencyKey
    )
      .pipe(
        finalize(() => this.isSubmitting.set(false))
      )
      .subscribe({

        next: () => {
          this.successMessage.set(
            'Transaction created successfully.'
          );

          this.transactionCreated.emit();
        },

        error: (error: HttpErrorResponse) => {
          this.handleError(error);
        }

      });
  }

  cancel(): void {
    if (!this.isSubmitting()) {
      this.cancelled.emit();
    }
  }

  private getCurrentDateTime(): string {
    const now = new Date();
    const offset = now.getTimezoneOffset();

    return new Date(now.getTime() - offset * 60_000)
      .toISOString()
      .slice(0, 16);
  }

  private handleError(error: HttpErrorResponse): void {

    if (error.status === 400) {
      this.errorMessage.set(
        error.error?.message || 'Please check the transaction details.'
      );
      return;
    }

    if (error.status === 401) {
      this.errorMessage.set('Your session has expired. Please sign in again.');
      return;
    }

    if (error.status === 403) {
      this.errorMessage.set('You do not have permission to create transactions.');
      return;
    }

    if (error.status === 409) {
      this.errorMessage.set(
        'A transaction with this idempotency key already exists.'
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
      error.error?.message || 'Transaction creation failed.'
    );
  }
}
