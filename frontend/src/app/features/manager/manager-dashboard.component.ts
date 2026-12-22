import { Component, inject, OnInit, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { TravelService } from '../../core/services/travel.service';
import { BookingService } from '../../core/services/booking.service';
import { PaymentService } from '../../core/services/payment.service';
import { FeedbackService } from '../../core/services/feedback.service';
import { ToastService } from '../../core/services/toast.service';
import { Confirmable } from '../../shared/decorators/confirm.decorator';
import { Travel } from '../../core/interfaces/travel.interface';
import { Booking, TravelBookingStats } from '../../core/interfaces/booking.interface';
import { Feedback, RatingSummary } from '../../core/interfaces/feedback.interface';
import { Pagination } from '../../core/interfaces/pagination.interface';
import { DateTimePipe } from '../../shared/pipes/date-time-pipe';
import { StarRatingComponent } from '../../shared/components/star-rating/star-rating.component';
import { PaginationComponent } from '../../shared/components/pagination/pagination.component';
import { EntityNameComponent } from '../../shared/components/entity-name/entity-name.component';

interface TravelWithStats {
  travel: Travel;
  stats: TravelBookingStats | null;
}

@Component({
  selector: 'app-manager-dashboard',
  standalone: true,
  imports: [RouterLink, CurrencyPipe, DateTimePipe, StarRatingComponent, PaginationComponent, EntityNameComponent],
  templateUrl: './manager-dashboard.component.html',
})
export class ManagerDashboardComponent implements OnInit {
  private authService = inject(AuthService);
  private travelService = inject(TravelService);
  private bookingService = inject(BookingService);
  private paymentService = inject(PaymentService);
  private feedbackService = inject(FeedbackService);
  private toast = inject(ToastService);

  loading = signal(true);
  travels = signal<TravelWithStats[]>([]);
  totalTrips = signal(0);
  totalTravelers = signal(0);
  totalIncome = signal(0);
  availableIncome = signal(0);
  managerSummary = signal<RatingSummary | null>(null);

  selectedTravelId = signal<string | null>(null);
  subscribers = signal<Booking[]>([]);
  subscribersLoading = signal(false);

  feedbacks = signal<Pagination<Feedback> | null>(null);
  feedbackPage = signal(0);
  itemsPerPage = 5;

  ngOnInit(): void {
    const userId = this.authService.currentUser()?.id;
    if (!userId) return;

    this.loadTravels(userId);
    this.loadFeedback(userId, 0);

    this.paymentService.getManagerIncome(userId).pipe(catchError(() => of(null))).subscribe(income => {
      this.totalIncome.set(Number(income?.total_income ?? 0));
    });

    this.paymentService.getUserEarnings(userId).pipe(catchError(() => of([]))).subscribe(earnings => {
      this.availableIncome.set(earnings.reduce((sum, p) => sum + Number(p.price || 0), 0));
    });

    this.feedbackService.getManagerSummary(userId).pipe(catchError(() => of(null))).subscribe(summary => {
      this.managerSummary.set(summary);
    });
  }

  private loadTravels(userId: string): void {
    this.travelService.getUserTravels(userId, 100, 0).subscribe({
      next: page => {
        this.totalTrips.set(page.totalElements);

        if (page.content.length === 0) {
          this.travels.set([]);
          this.totalTravelers.set(0);
          this.loading.set(false);
          return;
        }

        forkJoin(page.content.map(travel =>
          this.bookingService.getTravelStats(travel.id).pipe(
            catchError(() => of(null)),
            map(stats => ({ travel, stats }))
          )
        )).subscribe({
          next: travels => {
            this.travels.set(travels);
            this.totalTravelers.set(travels.reduce((sum, t) => sum + (t.stats?.travelers ?? 0), 0));
            this.loading.set(false);
          },
          error: () => this.loading.set(false)
        });
      },
      error: () => this.loading.set(false)
    });
  }

  private loadFeedback(userId: string, page: number): void {
    this.feedbackService.getManagerFeedbacks(userId, this.itemsPerPage, page)
      .pipe(catchError(() => of(null)))
      .subscribe(feedbacks => {
        this.feedbacks.set(feedbacks);
        this.feedbackPage.set(page);
      });
  }

  feedbackPageChange(newPage: number): void {
    const userId = this.authService.currentUser()?.id;
    if (!userId) return;
    this.loadFeedback(userId, newPage);
  }

  toggleSubscribers(travelId: string): void {
    if (this.selectedTravelId() === travelId) {
      this.selectedTravelId.set(null);
      this.subscribers.set([]);
      return;
    }

    this.selectedTravelId.set(travelId);
    this.subscribersLoading.set(true);
    this.bookingService.getTravelSubscribers(travelId)
      .pipe(catchError(() => of([])))
      .subscribe(subscribers => {
        this.subscribers.set(subscribers);
        this.subscribersLoading.set(false);
      });
  }

  @Confirmable('Unsubscribe subscriber', 'Cancel this booking and refund the traveler? This is only possible until 3 days before departure.')
  onUnsubscribe(travelId: string, subscriberId: string): void {
    this.bookingService.unsubscribeSubscriber(travelId, subscriberId).subscribe({
      next: () => {
        this.toast.show('success', 'Subscriber unsubscribed successfully.');
        this.bookingService.getTravelSubscribers(travelId)
          .pipe(catchError(() => of([])))
          .subscribe(subscribers => this.subscribers.set(subscribers));
        const userId = this.authService.currentUser()?.id;
        if (userId) this.loadTravels(userId);
      },
      error: err => {
        this.toast.show('error', err.error?.message || 'Failed to unsubscribe subscriber.');
      }
    });
  }
}
