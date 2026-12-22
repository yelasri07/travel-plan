import { inject, Service } from '@angular/core';
import { catchError, forkJoin, map, Observable, of } from 'rxjs';
import { ManagerRanking } from '../interfaces/manager-ranking.interface';
import { BookingService } from './booking.service';
import { FeedbackService } from './feedback.service';
import { PaymentService } from './payment.service';
import { ReportService } from './report.service';
import { TravelService } from './travel.service';
import { UserService } from './user.service';

@Service()
export class ManagerRankingService {
    private userService = inject(UserService);
    private travelService = inject(TravelService);
    private bookingService = inject(BookingService);
    private paymentService = inject(PaymentService);
    private feedbackService = inject(FeedbackService);
    private reportService = inject(ReportService);

    // returns all the managers, the best score first
    getRanking(): Observable<ManagerRanking[]> {
        return forkJoin({
            users: this.userService.getUsers(1000, 0).pipe(catchError(() => of(null))),
            travels: this.travelService.getTravels(1000, 0).pipe(catchError(() => of(null))),
            reports: this.reportService.getAdminReports(1000, 0, undefined, 'MANAGER').pipe(catchError(() => of(null))),
            travelStats: this.travelService.getStats().pipe(catchError(() => of(null))),
            bookingStats: this.bookingService.getAdminStats().pipe(catchError(() => of(null))),
            paymentStats: this.paymentService.getAdminPaymentStats().pipe(catchError(() => of(null))),
            feedbackStats: this.feedbackService.getAdminStats().pipe(catchError(() => of(null)))
        }).pipe(map(res => {
            const travels = res.travels?.content ?? [];
            const reports = res.reports?.content ?? [];
            const managers = (res.users?.content ?? []).filter(user => user.role === 'TRAVEL_MANAGER');

            // 1. collect the numbers of each manager
            const ranking: ManagerRanking[] = managers.map(manager => {
                const feedback = res.feedbackStats?.managers.find(m => m.manager_id === manager.id);

                let travelers = 0;
                travels.filter(travel => travel.user_id === manager.id).forEach(travel => {
                    travelers += res.bookingStats?.per_travel[travel.id]?.completed ?? 0;
                });

                return {
                    id: manager.id,
                    username: manager.username,
                    rating: feedback?.average_rating ?? 0,
                    reviews: feedback?.count ?? 0,
                    income: Number(res.paymentStats?.income_by_manager[manager.id] ?? 0),
                    trips: res.travelStats?.by_manager[manager.id] ?? 0,
                    travelers: travelers,
                    reports: reports.filter(report => report.target_id === manager.id).length,
                    score: 0
                };
            });

            // 2. compare each manager with the best income and the most travelers
            const maxIncome = Math.max(0, ...ranking.map(manager => manager.income));
            const maxTravelers = Math.max(0, ...ranking.map(manager => manager.travelers));
            ranking.forEach(manager => manager.score = this.getScore(manager, maxIncome, maxTravelers));

            return ranking.sort((a, b) => b.score - a.score);
        }));
    }

    // score = 40% rating + 30% income + 20% travelers - 5 points per report (max -20)
    private getScore(manager: ManagerRanking, maxIncome: number, maxTravelers: number): number {
        const ratingPart = (manager.rating / 5) * 40;
        const incomePart = maxIncome > 0 ? (manager.income / maxIncome) * 30 : 0;
        const travelersPart = maxTravelers > 0 ? (manager.travelers / maxTravelers) * 20 : 0;
        const penalty = Math.min(manager.reports * 5, 20);

        const score = Math.max(0, ratingPart + incomePart + travelersPart - penalty);
        return Math.round(score * 10) / 10;
    }
}
