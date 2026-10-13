import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';

@Service()
export class TravelService {
    private http = inject(HttpClient)

    submitTravel(data: any) {
        return this.http.post(APIS.travel.travel, data)
    }

}
