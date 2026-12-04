import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';
import { PaymentMethods } from '../interfaces/payment.interface';

@Service()
export class PaymentService {
    private http = inject(HttpClient)

    createPaymentMethod(payload: any) {
        return this.http.post<PaymentMethods>(APIS.payment.methods, payload)
    }

    getPaymentMethods() {
        return this.http.get<PaymentMethods[]>(APIS.payment.methods)
    }

    updatePaymentMethod(id: string, payload: any) {
        return this.http.put(`${APIS.payment.methods}/${id}`, payload)
    }

    deletePaymentMethod(id: string) {
        return this.http.delete(`${APIS.payment.methods}/${id}`)
    }

    createOrder(travelId: string, managerId: string) {
        return this.http.post<{ id: string }>(`${APIS.payment.orders}/travels/${travelId}`, { manager_id: managerId });
    }

    captureOrder(orderId: string, travelId: string, managerId: string) {
        return this.http.post<any>(`${APIS.payment.orders}/${orderId}/capture`, { travel_id: travelId, manager_id: managerId });
    }

}
