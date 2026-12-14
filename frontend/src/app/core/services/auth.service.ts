import { HttpClient } from '@angular/common/http';
import { inject, Service, signal } from '@angular/core';
import { User } from '../interfaces/user.interface';
import { APIS } from '../environments/APIs';
import { catchError, of, tap } from 'rxjs';

@Service()
export class AuthService {
    private http = inject(HttpClient)

    readonly currentUser = signal<User | null>(null);

    fetchCurrentUser() {
        return this.http.get<User>(APIS.user.me).pipe(
            tap(respone => {
                this.currentUser.set(respone)
            }),
            catchError(() => {
                this.currentUser.set(null);
                return of(null);
            })
        );
    }

    setCurrentUser(user: User | null) {
        this.currentUser.set(user)
    }

    isAuthenticated() {
        return this.currentUser() != null
    }

    clearToken() {
        localStorage.removeItem('token')
    }

    getToken() {
        return localStorage.getItem('token')
    }

    login(data: any) {
        return this.http.post<User>(APIS.auth.login, data)
    }

    register(data: any) {
        return this.http.post<User>(APIS.auth.register, data)
    }

}
