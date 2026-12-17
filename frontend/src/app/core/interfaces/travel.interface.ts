export interface Travel {
    id: string,
    title: string,
    description: string,
    start_date: Date,
    end_date: Date,
    price: string,
    transportation_details: string,
    destinations: Destination[],
    activities: Activity[],
    user_id: string,
    created_at: Date,
    updated_at: Date,
    media_url: string[],
    status: 'UPCOMING' | 'COMPLETED'
}

export interface Destination {
    id: string,
    location: string,
    country: string,
    description: string,
    accommodation: string
}

export interface Activity {
    id: string,
    title: string,
    description: string
}
