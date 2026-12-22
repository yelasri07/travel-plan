import { Component, inject, OnInit, signal } from '@angular/core';
import { CurrencyPipe, TitleCasePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of } from 'rxjs';
import { BookingService } from '../../../../core/services/booking.service';
import { PaymentService } from '../../../../core/services/payment.service';
import { FeedbackService } from '../../../../core/services/feedback.service';
import { ReportService } from '../../../../core/services/report.service';
import { TravelService } from '../../../../core/services/travel.service';
import { UserService } from '../../../../core/services/user.service';
import { AuthService } from '../../../../core/services/auth.service';
import { Booking } from '../../../../core/interfaces/booking.interface';
import { Travel } from '../../../../core/interfaces/travel.interface';
import { Feedback, RatingSummary } from '../../../../core/interfaces/feedback.interface';
import { Pagination } from '../../../../core/interfaces/pagination.interface';
import { Report } from '../../../../core/interfaces/report.interface';
import { User } from '../../../../core/interfaces/user.interface';
import { DateTimePipe } from '../../../../shared/pipes/date-time-pipe';
import { StarRatingComponent } from '../../../../shared/components/star-rating/star-rating.component';
import { EntityNameComponent } from '../../../../shared/components/entity-name/entity-name.component';

@Component({
  selector: 'app-statistics',
  standalone: true,
  imports: [RouterLink, DateTimePipe, StarRatingComponent, CurrencyPipe, TitleCasePipe, EntityNameComponent],
  templateUrl: './statistics.component.html',
})
export class StatisticsComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private userService = inject(UserService);
  private authService = inject(AuthService);
  private bookingService = inject(BookingService);
  private paymentService = inject(PaymentService);
  private feedbackService = inject(FeedbackService);
  private reportService = inject(ReportService);
  private travelService = inject(TravelService);

  loading = signal(true);
  profileUser = signal<User | null>(null);
  isOwnProfile = signal(false);

  // own profile data
  tripHistory = signal<{ booking: Booking, travel: Travel | null }[]>([]);
  paymentStats = signal<{
    total_spent: number,
    completed_count: number,
    refunded_count: number,
    preferred_methods: Record<string, number>
  } | null>(null);
  myFeedbacks = signal<Pagination<Feedback> | null>(null);
  myReports = signal<Pagination<Report> | null>(null);

  pastTripsCount = signal(0);
  cancelledCount = signal(0);

  // public profile data
  managerSummary = signal<RatingSummary | null>(null);
  managerTravelsCount = signal(0);
  reportCount = signal(0);
  publicFeedbacks = signal<Pagination<Feedback> | null>(null);
  page = signal(0);
  feedbacksPage = signal(0);
  itemsPerPage = 5;

  ngOnInit(): void {
    const routeWithId = this.route.snapshot.paramMap.has('id') ? this.route : this.route.parent;
    routeWithId?.paramMap.subscribe(params => {
      const profileId = params.get('id');
      if (!profileId) return;

      this.loading.set(true);
      this.userService.getUser(profileId).subscribe({
        next: user => {
          this.profileUser.set(user);
          const own = this.authService.currentUser()?.id === user.id;
          this.isOwnProfile.set(own);
          if (own) {
            this.loadOwnData(user.id);
          } else {
            this.loadPublicData(user);
          }
        },
        error: () => this.loading.set(false)
      });
    });
  }

  private loadOwnData(userId: string): void {
    forkJoin({
      bookings: this.bookingService.getMyBookings().pipe(catchError(() => of([]))),
      paymentStats: this.paymentService.getMyPaymentStats().pipe(catchError(() => of(null))),
      reports: this.reportService.getMyReports(this.itemsPerPage, 0).pipe(catchError(() => of(null))),
      feedbacks: this.feedbackService.getUserFeedbacks(userId, this.itemsPerPage, 0).pipe(catchError(() => of(null)))
    }).subscribe({
      next: res => {
        this.paymentStats.set(res.paymentStats);
        this.myReports.set(res.reports);
        this.myFeedbacks.set(res.feedbacks);
        this.cancelledCount.set(res.bookings.filter(b => b.status === 'CANCLED').length);

        if (res.bookings.length === 0) {
          this.tripHistory.set([]);
          this.loading.set(false);
          return;
        }

        forkJoin(res.bookings.map(booking =>
          this.travelService.getTravel(booking.travel_id).pipe(
            map(travel => ({ booking, travel })),
            catchError(() => of({ booking, travel: null }))
          )
        )).subscribe({
          next: history => {
            this.tripHistory.set(history);
            this.pastTripsCount.set(history.filter(trip => this.tripStatus(trip) === 'Completed').length);
            this.loading.set(false);
          },
          error: () => this.loading.set(false)
        });
      },
      error: () => this.loading.set(false)
    });
  }

  private loadPublicData(user: User): void {
    if (user.role === 'TRAVEL_MANAGER') {
      forkJoin({
        summary: this.feedbackService.getManagerSummary(user.id).pipe(catchError(() => of(null))),
        feedbacks: this.feedbackService.getManagerFeedbacks(user.id, this.itemsPerPage, 0).pipe(catchError(() => of(null))),
        travels: this.travelService.getUserTravels(user.id, 1, 0).pipe(catchError(() => of(null))),
        reports: this.reportService.getTargetReportCount('MANAGER', user.id).pipe(catchError(() => of({ count: 0 })))
      }).subscribe({
        next: res => {
          this.managerSummary.set(res.summary);
          this.publicFeedbacks.set(res.feedbacks);
          this.managerTravelsCount.set(res.travels?.totalElements ?? 0);
          this.reportCount.set(res.reports.count);
          this.loading.set(false);
        },
        error: () => this.loading.set(false)
      });
    } else {
      this.feedbackService.getUserFeedbacks(user.id, this.itemsPerPage, 0).pipe(
        catchError(() => of(null))
      ).subscribe({
        next: feedbacks => {
          this.publicFeedbacks.set(feedbacks);
          this.loading.set(false);
        },
        error: () => this.loading.set(false)
      });
    }
  }

  // a paid trip is completed only when its end date is passed
  tripStatus(trip: { booking: Booking, travel: Travel | null }): string {
    if (trip.booking.status === 'CANCLED') return 'Cancelled';
    if (!trip.travel) return 'Travel deleted';
    if (new Date(trip.travel.end_date) > new Date()) return 'Upcoming';
    return 'Completed';
  }

  preferredMethods(): string {
    const methods = this.paymentStats()?.preferred_methods;
    if (!methods || Object.keys(methods).length === 0) return 'None';
    return Object.entries(methods).map(([name, count]) => `${name} (${count})`).join(', ');
  }
}
