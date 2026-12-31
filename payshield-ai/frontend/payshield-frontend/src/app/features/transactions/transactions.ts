
import {
  Component,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';

import { DatePipe, DecimalPipe } from '@angular/common';

import { AuthService } from '../../core/auth/auth.service';

import { TransactionService } from './services/transaction.service';

import {
  PaymentStatus,
  TransactionChannel,
  TransactionFilter,
  TransactionResponse,
  TransactionType,
} from './models/transaction.models';
import { CreateTransactionComponent } from './componenets/create-transaction/create-transaction';

@Component({
  selector: 'app-transactions',
  standalone: true,
  imports: [
    DatePipe,
    DecimalPipe,
    CreateTransactionComponent
  ], templateUrl: './transactions.html',
  styleUrl: './transactions.css',
})
export class TransactionsComponent implements OnInit {

  private readonly transactionService = inject(TransactionService);
  private readonly authService = inject(AuthService);

  readonly currentUser = this.authService.currentUser;

  readonly isAdmin = computed(() =>
    this.currentUser()?.roles.includes('ADMIN') ?? false
  );

  readonly transactions = signal<TransactionResponse[]>([]);
  readonly isLoading = signal(false);
  readonly errorMessage = signal('');

  readonly currentPage = signal(0);
  readonly pageSize = signal(20);
  readonly totalPages = signal(0);
  readonly totalElements = signal(0);
  readonly showCreateForm = signal(false);

  readonly selectedTransaction = signal<TransactionResponse | null>(null);
  readonly isLoadingDetails = signal(false);
  readonly detailsError = signal('');

  // Filter fields
  readonly customerRef = signal('');
  readonly merchantRef = signal('');
  readonly paymentStatus = signal<PaymentStatus | ''>('');
  readonly transactionType = signal<TransactionType | ''>('');
  readonly channel = signal<TransactionChannel | ''>('');
  readonly currency = signal('');
  readonly fromDate = signal('');
  readonly toDate = signal('');

  ngOnInit(): void {
    this.loadTransactions();
  }

  loadTransactions(): void {
    this.isLoading.set(true);
    this.errorMessage.set('');

    const from = this.fromDate();
    const to = this.toDate();

    if (from && to && from > to) {
      this.errorMessage.set(
        'From date cannot be later than To date.'
      );
      this.isLoading.set(false);
      return;
    }

    const filters: TransactionFilter = {
      customerRef: this.customerRef().trim() || undefined,
      merchantRef: this.merchantRef().trim() || undefined,
      paymentStatus: this.paymentStatus() || undefined,
      transactionType: this.transactionType() || undefined,
      channel: this.channel() || undefined,
      currency: this.currency().trim().toUpperCase() || undefined,

      fromDate: from
        ? this.toStartOfDayInstant(from)
        : undefined,

      toDate: to
        ? this.toEndOfDayInstant(to)
        : undefined,
    };


    this.transactionService
      .getTransactions(
        filters,
        this.currentPage(),
        this.pageSize(),
        'createdAt,desc'
      )
      .subscribe({
        next: (response) => {
          this.transactions.set(response.content);
          this.totalPages.set(response.totalPages);
          this.totalElements.set(response.totalElements);
          this.isLoading.set(false);
        },
        error: (error) => {
          console.error('Unable to load transactions:', error);

          this.errorMessage.set(
            error.error?.message ||
            'Unable to load transactions. Please try again.'
          );

          this.isLoading.set(false);
        },
      });
  }

  applyFilters(): void {
    this.currentPage.set(0);
    this.loadTransactions();
  }

  clearFilters(): void {
    this.customerRef.set('');
    this.merchantRef.set('');
    this.paymentStatus.set('');
    this.transactionType.set('');
    this.channel.set('');
    this.currency.set('');
    this.fromDate.set('');
    this.toDate.set('');

    this.currentPage.set(0);
    this.loadTransactions();
  }

  previousPage(): void {
    if (this.currentPage() > 0) {
      this.currentPage.update(page => page - 1);
      this.loadTransactions();
    }
  }

  nextPage(): void {
    if (this.currentPage() + 1 < this.totalPages()) {
      this.currentPage.update(page => page + 1);
      this.loadTransactions();
    }
  }

  getStatusClass(status: string): string {
    switch (status) {
      case 'AUTHORIZED':
        return 'status-authorized';
      case 'DECLINED':
        return 'status-declined';
      case 'FAILED':
        return 'status-failed';
      default:
        return '';
    }
  }


  private toStartOfDayInstant(date: string): string {
    const [year, month, day] = date.split('-').map(Number);

    return new Date(
      year,
      month - 1,
      day,
      0, 0, 0, 0
    ).toISOString();
  }

  private toEndOfDayInstant(date: string): string {
    const [year, month, day] = date.split('-').map(Number);

    return new Date(
      year,
      month - 1,
      day + 1,
      0, 0, 0, -1
    ).toISOString();
  }


  openTransactionDetails(id: string): void {
    this.selectedTransaction.set(null);
    this.isLoadingDetails.set(true);
    this.detailsError.set('');

    this.transactionService.getTransactionById(id).subscribe({
      next: (transaction) => {
        this.selectedTransaction.set(transaction);
        this.isLoadingDetails.set(false);
      },
      error: (error) => {
        this.isLoadingDetails.set(false);

        this.detailsError.set(
          error.status === 404
            ? 'Transaction not found.'
            : 'Unable to load transaction details.'
        );
      }
    });
  }

  closeTransactionDetails(): void {
    this.selectedTransaction.set(null);
    this.detailsError.set('');
  }

  openCreateForm(): void {
    if (this.isAdmin()) {
      this.showCreateForm.set(true);
    }
  }

  closeCreateForm(): void {
    this.showCreateForm.set(false);
  }

  onTransactionCreated(): void {
    this.showCreateForm.set(false);
    this.currentPage.set(0);
    this.loadTransactions();
  }
}
