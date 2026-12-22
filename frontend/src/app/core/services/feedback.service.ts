import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';
import { Feedback, RatingSummary } from '../interfaces/feedback.interface';
import { Pagination } from '../interfaces/pagination.interface';

@Service()
export class FeedbackService {
    private http = inject(HttpClient)

    // creates my feedback, or updates it if I already gave one
    saveFeedback(travelId: string, data: { rating: number, comment: string }) {
        return this.http.post<Feedback>(`${APIS.feedback.feedback}/travels/${travelId}`, data)
    }

    getTravelFeedbacks(travelId: string, itemsPerPage: number, page: number) {
        return this.http.get<Pagination<Feedback>>(`${APIS.feedback.feedback}/travels/${travelId}?size=${itemsPerPage}&page=${page}`)
    }

    // the backend returns an empty body (null) when I have no feedback yet
    getMyFeedback(travelId: string) {
        return this.http.get<Feedback | null>(`${APIS.feedback.feedback}/travels/${travelId}/me`)
    }

    getTravelSummary(travelId: string) {
        return this.http.get<RatingSummary>(`${APIS.feedback.feedback}/travels/${travelId}/summary`)
    }

    getManagerFeedbacks(managerId: string, itemsPerPage: number, page: number) {
        return this.http.get<Pagination<Feedback>>(`${APIS.feedback.feedback}/managers/${managerId}?size=${itemsPerPage}&page=${page}`)
    }

    getManagerSummary(managerId: string) {
        return this.http.get<RatingSummary>(`${APIS.feedback.feedback}/managers/${managerId}/summary`)
    }

    getUserFeedbacks(userId: string, itemsPerPage: number, page: number) {
        return this.http.get<Pagination<Feedback>>(`${APIS.feedback.feedback}/users/${userId}?size=${itemsPerPage}&page=${page}`)
    }

    getAdminFeedbacks(itemsPerPage: number, page: number) {
        return this.http.get<Pagination<Feedback>>(`${APIS.feedback.feedback}/admin/recent?size=${itemsPerPage}&page=${page}`)
    }

    getAdminStats() {
        return this.http.get<{
            average_rating: number,
            count: number,
            managers: { manager_id: string, average_rating: number, count: number }[]
        }>(`${APIS.feedback.feedback}/admin/stats`)
    }
}
