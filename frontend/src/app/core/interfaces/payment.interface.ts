export interface Payment {
    id: string,
    manager_id: string,
    price: number,
    status: string,
    travel_id: string,
    user_id: string
}

export interface PayoutStatusResponse {
  message: string;
  status: 'PROCESSING' | 'COMPLETED' | 'FAILED' | string;
  item_status?: string;
  batch_id?: string;
}
