import { Routes } from "@angular/router";
import { payoutPageGuard } from "../../core/guards/payout-page.guard";

export const profileRoutes: Routes = [
    {
        path: '',
        pathMatch: 'full',
        loadComponent: () => import('./pages/profile-home/profile-home.component').then(m => m.ProfileHomeComponent)
    },
    {
        path: 'travels',
        loadComponent: () => import('./pages/travels/travels.component').then(m => m.TravelsComponent)
    },
    {
        path: 'statistics',
        loadComponent: () => import('./pages/statistics/statistics.component').then(m => m.StatisticsComponent)
    },
    {
        path: 'payouts',
        loadComponent: () => import('./pages/payouts/payouts.component').then(m => m.PayoutsComponent),
        canActivate: [payoutPageGuard]
    },
    {
        path: "**",
        redirectTo: ''
    }
]