import { Routes } from "@angular/router";
import { adminGuard } from "../../core/guards/admin.guard";
import { travelManagerGuard } from "../../core/guards/travel-manager.guard";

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
        path: 'search',
        loadComponent: () => import('../../features/search/search.component').then(m => m.SearchComponent)
    },
    {
        path: 'manager',
        canActivate: [travelManagerGuard],
        loadComponent: () => import('../../features/manager/manager-dashboard.component').then(m => m.ManagerDashboardComponent)
    },
    {
        path: 'dashboard',
        canActivate: [adminGuard],
        loadComponent: () => import('../../features/dashboard/dashboard.component').then(m => m.DashboardComponent),
        loadChildren: () => import('../../features/dashboard/dashboard.routes').then(r => r.dashboardRoutes)
    },
    {
        path: 'profile/:id',
        loadComponent: () => import('../../features/profile/profile.component').then(m => m.ProfileComponent),
        loadChildren: () => import('../../features/profile/profile.routes').then(r => r.profileRoutes)
    },
    {
        path: "travel/:id/edit",
        // managers can edit their own travels (the page checks the owner)
        canActivate: [travelManagerGuard],
        loadComponent: () => import('../../features/create-edit-travel/create-edit-travel.component').then(m => m.CreateEditTravelComponent)
    },
    {
        path: "travel/:id",
        loadComponent: () => import('../../features/travel/travel.component').then(m => m.TravelComponent)
    },
    {
        path: 'travel',
        canActivate: [travelManagerGuard],
        loadComponent: () => import('../../features/create-edit-travel/create-edit-travel.component').then(m => m.CreateEditTravelComponent)
    }
]
