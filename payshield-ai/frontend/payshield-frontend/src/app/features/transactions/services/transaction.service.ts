
import { inject, Injectable } from '@angular/core';

import {
  HttpClient,
  HttpHeaders,
  HttpParams,
} from '@angular/common/http';

import { Observable } from 'rxjs';

import { API_BASE_URL } from '../../../core/api/api.config';

import {
  CreateTransactionRequest,
  TransactionResponse,
  TransactionFilter,
  PageResponse,
} from '../models/transaction.models';

@Injectable({
  providedIn: 'root',
})
export class TransactionService {

  private readonly http = inject(HttpClient);
  private readonly apiBaseUrl = inject(API_BASE_URL);

  private readonly transactionsUrl =
    `${this.apiBaseUrl}/transactions`;

  // CREATE TRANSACTION - ADMIN ONLY
  createTransaction(
    request: CreateTransactionRequest,
    idempotencyKey: string
  ): Observable<TransactionResponse> {
    return this.http.post<TransactionResponse>(
      this.transactionsUrl,
      request,
      {
        headers: {
          'Idempotency-Key': idempotencyKey
        }
      }
    );
  }

  // GET ALL TRANSACTIONS - ALL AUTHENTICATED USERS
  getTransactions(
    filters: TransactionFilter = {},
    page = 0,
    size = 20,
    sort = 'createdAt,desc'
  ): Observable<PageResponse<TransactionResponse>> {

    let params = new HttpParams()
      .set('page', page)
      .set('size', size)
      .set('sort', sort);

    Object.entries(filters).forEach(([key, value]) => {

      if (
        value !== undefined &&
        value !== null &&
        value !== ''
      ) {
        params = params.set(key, String(value));
      }

    });

    return this.http.get<PageResponse<TransactionResponse>>(
      this.transactionsUrl,
      { params }
    );
  }

  // GET TRANSACTION BY ID - ALL AUTHENTICATED USERS
  getTransactionById(
    id: string
  ): Observable<TransactionResponse> {

    return this.http.get<TransactionResponse>(
      `${this.transactionsUrl}/${encodeURIComponent(id)}`
    );
  }
}
