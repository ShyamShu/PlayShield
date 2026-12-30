
import { inject } from '@angular/core';
import {
  CanActivateFn,
  Router
} from '@angular/router';

import { AuthService } from '../auth/auth.service';
import { RoleName } from '../auth/auth.models';

export const roleGuard: CanActivateFn = (route) => {

  const authService = inject(AuthService);
  const router = inject(Router);

  const currentUser = authService.currentUser();

  if (!currentUser) {
    return router.createUrlTree(['/login']);
  }

  const allowedRoles = route.data['roles'] as RoleName[];

  if (!allowedRoles || allowedRoles.length === 0) {
    return true;
  }

  const hasRequiredRole = currentUser.roles.some(
    role => allowedRoles.includes(role)
  );

  if (hasRequiredRole) {
    return true;
  }

  return router.createUrlTree(['/403']);
};
