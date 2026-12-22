import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';
import { AdminBookingStats, Booking, TravelBookingStats } from '../interfaces/booking.interface';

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

    getMyBookings() {
        return this.http.get<Booking[]>(`${APIS.booking.book}/me`)
    }

    getTravelSubscribers(travelId: string) {
        return this.http.get<Booking[]>(`${APIS.booking.book}/travels/${travelId}/subscribers`)
    }

    unsubscribeSubscriber(travelId: string, userId: string) {
        return this.http.post(`${APIS.booking.book}/travels/${travelId}/subscribers/${userId}/unsubscribe`, {})
    }

    getTravelStats(travelId: string) {
        return this.http.get<TravelBookingStats>(`${APIS.booking.book}/travels/${travelId}/stats`)
    }

    getAdminStats() {
        return this.http.get<AdminBookingStats>(`${APIS.booking.book}/admin/stats`)
    }
}
