export interface Booking {
    id: string,
    price: number,
    created_at: Date,
    updated_at: Date,
    status: 'COMPLETED' | 'CANCLED',
    travel_id: string,
    user_id: string,
    payment_id: string | null
}

export interface TravelBookingStats {
    travelers: number,
    completed_bookings: number,
    cancelled_bookings: number
}

export interface AdminBookingStats {
    total_bookings: number,
    completed_bookings: number,
    cancelled_bookings: number,
    total_travelers: number,
    per_travel: Record<string, { completed: number, cancelled: number }>
}
