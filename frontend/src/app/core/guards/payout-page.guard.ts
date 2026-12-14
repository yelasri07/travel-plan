import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const payoutPageGuard: CanActivateFn = (route, state) => {
  const authService = inject(AuthService)
  const router = inject(Router);

  const profileId =
    route.paramMap.get('id') ?? route.parent?.paramMap.get('id');

  const currentUserId = authService.currentUser()?.id;

  if (profileId && currentUserId && profileId === currentUserId) {
    return true;
  }

  if (profileId) {
    router.navigate(["/profile", profileId])
  } else {
    router.navigateByUrl("/")
  }

  return true;
};
