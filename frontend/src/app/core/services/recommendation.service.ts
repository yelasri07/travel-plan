import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';
import { Travel } from '../interfaces/travel.interface';

@Service()
export class RecommendationService {
    private http = inject(HttpClient)

    // the backend returns travels with the same fields as a normal travel,
    // so we can show them with the travel card
    getMyRecommendations() {
        return this.http.get<Travel[]>(APIS.recommendation.me)
    }
}
