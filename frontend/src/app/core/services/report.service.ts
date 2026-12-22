import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';
import { Pagination } from '../interfaces/pagination.interface';
import { Report, ReportStatus, ReportTargetType } from '../interfaces/report.interface';

@Service()
export class ReportService {
    private http = inject(HttpClient)

    createReport(data: { target_type: ReportTargetType, target_id: string, reason: string }) {
        return this.http.post<Report>(`${APIS.report.reports}`, data)
    }

    getMyReports(itemsPerPage: number, page: number) {
        return this.http.get<Pagination<Report>>(`${APIS.report.reports}/me?size=${itemsPerPage}&page=${page}`)
    }

    getAdminReports(itemsPerPage: number, page: number, status?: ReportStatus, targetType?: ReportTargetType) {
        const params = [`size=${itemsPerPage}`, `page=${page}`];
        if (status) params.push(`status=${status}`);
        if (targetType) params.push(`targetType=${targetType}`);
        return this.http.get<Pagination<Report>>(`${APIS.report.reports}/admin?${params.join('&')}`)
    }

    updateReportStatus(id: string, data: { status: ReportStatus, admin_note: string }) {
        return this.http.patch<Report>(`${APIS.report.reports}/admin/${id}/status`, data)
    }

    getTargetReportCount(targetType: ReportTargetType, targetId: string) {
        return this.http.get<{ count: number }>(`${APIS.report.reports}/targets/${targetType}/${targetId}/count`)
    }
}
