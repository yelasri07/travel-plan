import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService)
  const jwt = authService.getToken();
  const router = inject(Router)

  req = req.clone({
    headers: req.headers.set('Authorization', 'Bearer ' + jwt)
  })

  return next(req).pipe(
    catchError(err => {
      if (err.status === 401) {
        authService.currentUser.set(null)
        authService.clearToken()
        // these pages are public, so we do not send the user to the login page
        const isPublicPage = location.pathname.startsWith("/auth") || location.pathname === "/privacy"
        if (!isPublicPage) {
          router.navigateByUrl('/auth/sign-in')
        }
      }
      return throwError(() => err)
    })
  );
};
