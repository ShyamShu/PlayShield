
import { Injectable } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';

import { ApiError } from './api-error.model';

@Injectable({
  providedIn: 'root'
})
export class ErrorMapperService {

  map(error: HttpErrorResponse): ApiError {

    const backendError = error.error as Partial<ApiError> | null;

    return {
      status: backendError?.status ?? error.status,

      code: backendError?.code ?? 'UNKNOWN_ERROR',

      message: backendError?.message ??
        this.getDefaultMessage(error.status),

      fieldErrors: backendError?.fieldErrors ?? [],

      traceId: backendError?.traceId ?? ''
    };
  }

  private getDefaultMessage(status: number): string {

    switch (status) {

      case 400:
        return 'Please check your input and try again.';

      case 401:
        return 'Your session has expired. Please sign in again.';

      case 403:
        return 'You do not have permission for this action.';

      case 404:
        return 'The requested resource was not found.';

      case 409:
        return 'The resource was modified by someone else.';

      case 429:
        return 'Too many requests. Please try again shortly.';

      case 0:
        return 'Unable to connect to PayShield backend.';

      default:
        return 'Something went wrong. Please try again.';
    }
  }
}
