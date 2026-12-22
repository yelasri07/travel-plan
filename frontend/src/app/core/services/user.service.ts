import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';
import { User } from '../interfaces/user.interface';
import { Pagination } from '../interfaces/pagination.interface';

@Service()
export class UserService {
    private http = inject(HttpClient)

    getUser(userId: string) {
        return this.http.get<User>(APIS.user.users + "/" + userId)
    }

    createUser(data: any) {
        return this.http.post(APIS.user.users, data)
    }

    updateUser(data: any, userId: string) {
        return this.http.put(APIS.user.users + "/" + userId, data)
    }

    getUsers(itemsPerPage: number, page: number) {
        return this.http.get<Pagination<User>>(`${APIS.user.users}?size=${itemsPerPage}&page=${page}&sort=createdAt`)
    }

    deleteUser(userId: string) {
        return this.http.delete(`${APIS.user.users}/${userId}`)
    }

    deleteMyAccount() {
        return this.http.delete(`${APIS.user.users}/me`)
    }

    getStats() {
        return this.http.get<{ total: number, travelers: number, managers: number, admins: number }>(`${APIS.user.users}/stats`)
    }
}
