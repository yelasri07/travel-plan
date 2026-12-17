export interface Feedback {
    id: string,
    travel_id: string,
    user_id: string,
    username: string,
    manager_id: string,
    rating: number,
    comment: string,
    created_at: Date,
    updated_at: Date
}

export interface RatingSummary {
    average_rating: number,
    count: number
}
