import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { inject } from '@angular/core';

export const travelManagerGuard: CanActivateFn = (route, state) => {
  const authService = inject(AuthService)
  const router = inject(Router)

  if (authService.currentUser()?.role === "ADMIN" || authService.currentUser()?.role === "TRAVEL_MANAGER") {
    return true
  }

  router.navigateByUrl("/");
  return false
};
