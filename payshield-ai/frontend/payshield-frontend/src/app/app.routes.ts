
import { Routes } from '@angular/router';

import { LoginComponent } from './features/auth/login/login';
import { RegisterComponent } from './features/auth/register/register';
import { DashboardComponent } from './features/dashboard/dashboard';

import { AppShellComponent } from './layouts/app-shell/app-shell';

import {
  authGuard,
  guestGuard,
} from './core/guards/auth.guard';
import { TransactionsComponent } from './features/transactions/transactions';
import { CasesListComponent } from './features/cases/pages/cases-list/cases-list';
import { CaseDetailComponent } from './features/cases/pages/case-detail/case-detail';

export const routes: Routes = [

  {
    path: 'login',
    component: LoginComponent,
    canActivate: [guestGuard],
  },

  {
    path: 'register',
    component: RegisterComponent,
    canActivate: [guestGuard],
  },

  {
    path: '',
    component: AppShellComponent,
    canActivate: [authGuard],
    children: [
      {
        path: '',
        component: DashboardComponent,
      },
      {
        path: 'transactions',
        component: TransactionsComponent,
      },
      {
        path: 'cases',
        component: CasesListComponent,
      },
      {
        path: 'cases/:caseId',
        component: CaseDetailComponent,
      },
    ],
  },

  {
    path: '**',
    redirectTo: '',
  },
];
