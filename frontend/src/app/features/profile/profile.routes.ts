import { Routes } from "@angular/router";
import { travelManagerGuard } from "../../core/guards/travel-manager.guard";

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
        path: "**",
        redirectTo: 'travels'
    }
]