import { Routes } from "@angular/router";

export const profileRoutes: Routes = [
    {
        path: '',
        pathMatch: 'full',
        redirectTo: 'travels'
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