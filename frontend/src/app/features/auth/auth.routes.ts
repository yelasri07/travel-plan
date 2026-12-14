import { Routes } from '@angular/router';
import { LoginComponent } from './pages/login/login.component';
import { RegisterComponent } from './pages/register/register.component';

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
        path: "sign-up",
        component: RegisterComponent
    },
    {
        path: "**",
        redirectTo: "sign-in"
    }
];
