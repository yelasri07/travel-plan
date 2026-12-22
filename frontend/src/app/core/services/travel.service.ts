import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';
import { Travel } from '../interfaces/travel.interface';
import { Pagination } from '../interfaces/pagination.interface';

@Service()
export class TravelService {
    private http = inject(HttpClient)


    getTravels(itemsPerPage: number, page: number) {
        return this.http.get<Pagination<Travel>>(`${APIS.travel.travel}?size=${itemsPerPage}&page=${page}&sort=createdAt,desc`)
    }

    getUserTravels(userId: string, itemsPerPage: number, page: number) {
        return this.http.get<Pagination<Travel>>(`${APIS.travel.travel}/users/${userId}?size=${itemsPerPage}&page=${page}&sort=createdAt,desc`)
    }

    submitTravel(data: any) {
        return this.http.post<Travel>(APIS.travel.travel, data)
    }

    updateTravel(data: any, travelId: string) {
        return this.http.put<Travel>(APIS.travel.travel + '/' + travelId, data)
    }

    getTravel(travelId: string) {
        return this.http.get<Travel>(APIS.travel.travel + '/' + travelId)
    }

    deleteTravel(travelId: string) {
        return this.http.delete(`${APIS.travel.travel}/${travelId}`)
    }

    getStats() {
        return this.http.get<{
            total: number,
            past: number,
            upcoming: number,
            by_manager: Record<string, number>
        }>(`${APIS.travel.travel}/stats`)
    }
}
