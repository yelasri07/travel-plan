import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';

export type bookingStatus = 'COMPLETED' | 'PENDING' | ''

@Service()
export class BookingService {
    private http = inject(HttpClient)

    submitBooking(travelId: string) {
        return this.http.post<{ message: string }>(`${APIS.booking.book}/travels/${travelId}`, {})
    }

    checkBooking(travelId: string) {
        return this.http.post<{ status: bookingStatus }>(`${APIS.booking.book}/travels/${travelId}/check`, {})
    }

    cancelBooking(travelId: string) {
        return this.http.post(`${APIS.booking.book}/travels/${travelId}/cancel`, {})
    }
}
