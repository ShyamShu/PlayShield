
export type TransactionType =
  | 'PURCHASE'
  | 'REFUND'
  | 'TRANSFER'
  | 'WITHDRAWAL';

export type PaymentStatus =
  | 'AUTHORIZED'
  | 'DECLINED'
  | 'FAILED';

export type TransactionChannel =
  | 'ONLINE'
  | 'MOBILE'
  | 'CARD_PRESENT'
  | 'ATM';

export interface CreateTransactionRequest {
  customerRef: string;
  merchantRef: string;
  amount: number;
  currency: string;
  transactionType: TransactionType;
  paymentStatus: PaymentStatus;
  channel: TransactionChannel;
  deviceRef?: string;
  description?: string;
  occurredAt: string;
}

export interface TransactionResponse {
  id: string;
  customerRef: string;
  merchantRef: string;
  amount: number;
  currency: string;
  transactionType: TransactionType;
  paymentStatus: PaymentStatus;
  channel: TransactionChannel;
  deviceRef: string | null;
  description: string | null;
  createdAt: string;
  submittedBy: string;
  occurredAt: string;
}

export interface TransactionFilter {
  customerRef?: string;
  merchantRef?: string;
  paymentStatus?: PaymentStatus;
  transactionType?: TransactionType;
  channel?: TransactionChannel;
  currency?: string;
  fromDate?: string;
  toDate?: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  numberOfElements: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  validationErrors: Record<string, string>;
}
