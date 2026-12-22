import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { noAuthGuard } from './core/guards/no-auth.guard';

export const routes: Routes = [
    {
        // no guard here: everybody can read it, logged in or not
        path: 'privacy',
        loadComponent: () => import('./features/privacy/privacy.component').then(m => m.PrivacyComponent)
    },
    {
        path: '',
        canActivateChild: [noAuthGuard],
        loadComponent: () => import('./layouts/main/main.component').then(m => m.MainComponent),
        loadChildren: () => import('./layouts/main/main.routes').then(r => r.mainRoutes)
    },
    {
        path: 'auth',
        canActivateChild: [authGuard],
        loadComponent: () =>
            import('./features/auth/auth.component').then((m) => m.AuthComponent),
        loadChildren: () =>
            import('./features/auth/auth.routes').then((r) => r.authRoutes),
    },
    {
        path: "**",
        redirectTo: '/'
    }
];
