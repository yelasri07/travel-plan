import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { CurrencyPipe, KeyValuePipe, TitleCasePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, of } from 'rxjs';
import { UserService } from '../../../../core/services/user.service';
import { TravelService } from '../../../../core/services/travel.service';
import { BookingService } from '../../../../core/services/booking.service';
import { PaymentService } from '../../../../core/services/payment.service';
import { FeedbackService } from '../../../../core/services/feedback.service';
import { ReportService } from '../../../../core/services/report.service';
import { ManagerRankingService } from '../../../../core/services/manager-ranking.service';
import { ManagerRanking } from '../../../../core/interfaces/manager-ranking.interface';
import { AdminBookingStats } from '../../../../core/interfaces/booking.interface';
import { Feedback } from '../../../../core/interfaces/feedback.interface';
import { Report } from '../../../../core/interfaces/report.interface';
import { DateTimePipe } from '../../../../shared/pipes/date-time-pipe';
import { StarRatingComponent } from '../../../../shared/components/star-rating/star-rating.component';
import { EntityNameComponent } from '../../../../shared/components/entity-name/entity-name.component';

interface TravelRanking {
  id: string,
  title: string,
  rating: number,
  reviews: number
}

@Component({
  selector: 'app-overview',
  standalone: true,
  imports: [CurrencyPipe, KeyValuePipe, TitleCasePipe, RouterLink, DateTimePipe, StarRatingComponent, EntityNameComponent],
  templateUrl: './overview.component.html',
})
export class OverviewComponent implements OnInit {
  private userService = inject(UserService);
  private travelService = inject(TravelService);
  private bookingService = inject(BookingService);
  private paymentService = inject(PaymentService);
  private feedbackService = inject(FeedbackService);
  private reportService = inject(ReportService);
  private managerRankingService = inject(ManagerRankingService);

  loading = signal(true);
  userStats = signal<{ total: number, travelers: number, managers: number, admins: number } | null>(null);
  travelStats = signal<{ total: number, past: number, upcoming: number, by_manager: Record<string, number> } | null>(null);
  bookingStats = signal<AdminBookingStats | null>(null);
  paymentStats = signal<{
    total_income: number,
    completed_count: number,
    refunded_count: number,
    monthly_income: Record<string, number>,
    income_by_manager: Record<string, number>
  } | null>(null);
  feedbackStats = signal<{ average_rating: number, count: number } | null>(null);
  totalReports = signal(0);
  managerRanking = signal<ManagerRanking[]>([]);
  topTravels = signal<TravelRanking[]>([]);
  recentFeedback = signal<Feedback[]>([]);
  recentReports = signal<Report[]>([]);
  monthlyIncome = computed(() => this.paymentStats()?.monthly_income ?? {});

  ngOnInit(): void {
    forkJoin({
      usersStats: this.userService.getStats().pipe(catchError(() => of(null))),
      travelStats: this.travelService.getStats().pipe(catchError(() => of(null))),
      bookingStats: this.bookingService.getAdminStats().pipe(catchError(() => of(null))),
      paymentStats: this.paymentService.getAdminPaymentStats().pipe(catchError(() => of(null))),
      feedbackStats: this.feedbackService.getAdminStats().pipe(catchError(() => of(null))),
      feedbacks: this.feedbackService.getAdminFeedbacks(1000, 0).pipe(catchError(() => of(null))),
      reports: this.reportService.getAdminReports(1000, 0).pipe(catchError(() => of(null))),
      ranking: this.managerRankingService.getRanking(),
      travels: this.travelService.getTravels(1000, 0).pipe(catchError(() => of(null)))
    }).subscribe(res => {
      this.userStats.set(res.usersStats);
      this.travelStats.set(res.travelStats);
      this.bookingStats.set(res.bookingStats);
      this.paymentStats.set(res.paymentStats);
      this.feedbackStats.set(res.feedbackStats ? {
        average_rating: res.feedbackStats.average_rating,
        count: res.feedbackStats.count
      } : null);

      const feedbacksContent = res.feedbacks?.content ?? [];
      const reportsContent = res.reports?.content ?? [];
      const travelsContent = res.travels?.content ?? [];

      this.totalReports.set(res.reports?.totalElements ?? 0);
      this.recentFeedback.set(feedbacksContent.slice(0, 5));
      this.recentReports.set(reportsContent.slice(0, 5));

      // only the 5 best managers here, the Managers page shows all of them
      this.managerRanking.set(res.ranking.slice(0, 5));

      const travelFeedback = new Map<string, { sum: number, count: number }>();
      feedbacksContent.forEach(feedback => {
        const current = travelFeedback.get(feedback.travel_id) ?? { sum: 0, count: 0 };
        current.sum += feedback.rating;
        current.count++;
        travelFeedback.set(feedback.travel_id, current);
      });
      const travelTitles = new Map(travelsContent.map(travel => [travel.id, travel.title]));
      const topTravels: TravelRanking[] = Array.from(travelFeedback.entries())
        .map(([id, value]) => ({
          id,
          title: travelTitles.get(id) ?? id,
          rating: Math.round((value.sum / value.count) * 10) / 10,
          reviews: value.count
        }))
        .sort((a, b) => b.rating - a.rating || b.reviews - a.reviews)
        .slice(0, 5);

      this.topTravels.set(topTravels);
      this.loading.set(false);
    });
  }
}
