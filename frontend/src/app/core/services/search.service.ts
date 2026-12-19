import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';
import { Pagination } from '../interfaces/pagination.interface';
import { SearchFilters } from '../interfaces/search.interface';
import { Travel } from '../interfaces/travel.interface';

@Service()
export class SearchService {
    private http = inject(HttpClient)

    // the backend returns travels with the same fields as a normal travel,
    // so we can show them with the travel card
    search(query: string, filters: SearchFilters, page: number, size: number) {
        let params = new HttpParams()
            .set('page', page)
            .set('size', size);

        if (query.trim()) {
            params = params.set('q', query.trim());
        }
        if (filters.country) {
            params = params.set('country', filters.country);
        }
        if (filters.minPrice !== null) {
            params = params.set('minPrice', filters.minPrice);
        }
        if (filters.maxPrice !== null) {
            params = params.set('maxPrice', filters.maxPrice);
        }
        if (filters.startDate) {
            params = params.set('startDate', filters.startDate);
        }
        if (filters.endDate) {
            params = params.set('endDate', filters.endDate);
        }

        return this.http.get<Pagination<Travel>>(APIS.search.search, { params });
    }

    autocomplete(query: string, limit: number = 8) {
        const params = new HttpParams()
            .set('q', query)
            .set('limit', limit);

        return this.http.get<string[]>(APIS.search.autocomplete, { params });
    }
}
