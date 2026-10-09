import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../../../core/environments/APIs';

@Service()
export class DashboardService {
    private http = inject(HttpClient)

    createUser(data: any) {
        return this.http.post(APIS.user.create, data)
    }
}
