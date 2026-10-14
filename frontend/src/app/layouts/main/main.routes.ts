import { Routes } from "@angular/router";
import { adminGuard } from "../../core/guards/admin-guard";

export const mainRoutes: Routes = [
    {
        path: '',
        pathMatch: "full",
        redirectTo: 'feed'
    },
    {
        path: 'feed',
        loadComponent: () => import('../../features/feed/feed.component').then(m => m.FeedComponent)
    },
    {
        path: 'dashboard',
        canActivate: [adminGuard],
        loadComponent: () => import('../../features/dashboard/dashboard.component').then(m => m.DashboardComponent),
        loadChildren: () => import('../../features/dashboard/dashboard.routes').then(r => r.dashboardRoutes)
    },
    {
        path: "travel/:id/edit",
        loadComponent: () => import('../../features/create-edit-travel/create-edit-travel.component').then(m => m.CreateEditTravelComponent)
    },
    {
        path: 'travel',
        canActivate: [adminGuard],
        loadComponent: () => import('../../features/create-edit-travel/create-edit-travel.component').then(m => m.CreateEditTravelComponent)
    }
]
