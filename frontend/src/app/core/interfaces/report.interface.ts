export type ReportTargetType = 'MANAGER' | 'TRAVELER' | 'TRAVEL';
export type ReportStatus = 'PENDING' | 'UNDER_REVIEW' | 'RESOLVED' | 'DISMISSED';

export interface Report {
    id: string,
    reporter_id: string,
    reporter_username: string,
    target_type: ReportTargetType,
    target_id: string,
    reason: string,
    status: ReportStatus,
    admin_note: string,
    created_at: Date,
    updated_at: Date
}
