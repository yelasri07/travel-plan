import { Routes } from '@angular/router';
import { LoginComponent } from './pages/login/login.component';

export const authRoutes: Routes = [
    {
        path: "",
        pathMatch: "full",
        redirectTo: "sign-in"
    },
    {
        path: "sign-in",
        component: LoginComponent
    },
    {
        path: "**",
        redirectTo: "sign-in"
    }
];
