import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../../../core/environments/APIs';
import { User } from '../../../core/interfaces/user.interface';
import { Pagination } from '../../../core/interfaces/pagination.interface';

@Service()
export class DashboardService {
    private http = inject(HttpClient)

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
}
