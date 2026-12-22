import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';
import { Payment, PayoutStatusResponse } from '../interfaces/payment.interface';
import { Observable } from 'rxjs';

@Service()
export class PaymentService {
    private http = inject(HttpClient)

    createOrder(travelId: string, managerId: string) {
        return this.http.post<{ id: string }>(`${APIS.payment.orders}/travels/${travelId}`, { manager_id: managerId });
    }

    captureOrder(orderId: string, travelId: string, managerId: string) {
        return this.http.post<any>(`${APIS.payment.orders}/${orderId}/capture`, { travel_id: travelId, manager_id: managerId });
    }

    getUserEarnings(userId: string) {
        return this.http.get<Payment[]>(`${APIS.payment.users}/${userId}/earnings`)
    }

    // all the money earned by the manager, already withdrawn or not
    getManagerIncome(userId: string) {
        return this.http.get<{ total_income: number }>(`${APIS.payment.users}/${userId}/income`)
    }

    requestWithdrawal(email: string): Observable<Record<string, string>> {
        return this.http.post<Record<string, string>>(
            `${APIS.payout.withdrawal}`,
            { email }
        );
    }

    checkPayoutStatus(): Observable<PayoutStatusResponse> {
        return this.http.post<PayoutStatusResponse>(
            `${APIS.payout.status}`,
            {}
        );
    }

    getMyPaymentStats() {
        return this.http.get<{
            total_spent: number,
            completed_count: number,
            refunded_count: number,
            preferred_methods: Record<string, number>
        }>(`${APIS.payment.payments}/me/stats`);
    }

    getAdminPaymentStats() {
        return this.http.get<{
            total_income: number,
            completed_count: number,
            refunded_count: number,
            monthly_income: Record<string, number>,
            income_by_manager: Record<string, number>
        }>(`${APIS.payment.payments}/admin/stats`);
    }

}
