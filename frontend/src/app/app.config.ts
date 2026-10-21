import { ApplicationConfig, ErrorHandler, inject, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { AuthService } from './core/services/auth.service';
import { firstValueFrom } from 'rxjs';
import { authInterceptor } from './core/interceptors/auth-interceptor';
import { ErrorHandlerService } from './core/services/error-handler.service';
import { ConfirmDialogService } from './core/services/confirm-dialog.service';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withInterceptors([authInterceptor])),
    {
      provide: ErrorHandler,
      useClass: ErrorHandlerService
    },
    provideAppInitializer(() => {
      inject(ConfirmDialogService)
      const authService = inject(AuthService)
      return firstValueFrom(
        authService.fetchCurrentUser()
      )
    })
  ]
};
