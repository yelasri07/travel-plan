import { Routes } from "@angular/router";

export const dashboardRoutes: Routes = [
    {
        path: '',
        pathMatch: 'full',
        redirectTo: 'users'
    },
    {
        path: 'users',
        loadComponent: () => import('./pages/users/users.component').then(m => m.UsersComponent)
    },
    {
        path: 'travels',
        loadComponent: () => import('./pages/travels/travels.component').then(m => m.TravelsComponent)
    },
    {
        path: 'payments',
        loadComponent: () => import('./pages/payments/payments.component').then(m => m.PaymentsComponent)
    }
]