export interface PaymentMethods {
    id: string,
    provider: string,
    description?: string,
    created_at: Date,
    updated_at: Date,
}