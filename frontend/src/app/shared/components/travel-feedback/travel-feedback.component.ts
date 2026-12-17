import { Component, inject, input, OnInit, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { FeedbackService } from '../../../core/services/feedback.service';
import { BookingService } from '../../../core/services/booking.service';
import { ToastService } from '../../../core/services/toast.service';
import { Feedback, RatingSummary } from '../../../core/interfaces/feedback.interface';
import { Pagination } from '../../../core/interfaces/pagination.interface';
import { StarRatingComponent } from '../star-rating/star-rating.component';
import { PaginationComponent } from '../pagination/pagination.component';
import { DateTimePipe } from '../../pipes/date-time-pipe';
import { IsPastDatePipe } from '../../pipes/is-past-date-pipe';

@Component({
  imports: [ReactiveFormsModule, StarRatingComponent, PaginationComponent, DateTimePipe],
  selector: 'app-travel-feedback',
  styleUrl: './travel-feedback.component.css',
  templateUrl: './travel-feedback.component.html',
})
export class TravelFeedbackComponent implements OnInit {
  private feedbackService = inject(FeedbackService);
  private bookingService = inject(BookingService);
  private toast = inject(ToastService);

  travelId = input.required<string>();
  endDate = input.required<Date>();

  itemsPerPage = 5;
  page = signal<number>(0);
  summary = signal<RatingSummary | null>(null);
  feedbacks = signal<Pagination<Feedback> | null>(null);
  loading = signal<boolean>(true);

  // true only when the travel ended and I have a completed booking
  canGiveFeedback = signal<boolean>(false);
  myFeedback = signal<Feedback | null>(null);
  isSubmitting = signal<boolean>(false);

  stars = [1, 2, 3, 4, 5];

  feedbackForm = new FormGroup({
    rating: new FormControl(0, [Validators.min(1), Validators.max(5)]),
    comment: new FormControl('', [Validators.maxLength(1000)])
  });

  ngOnInit(): void {
    this.loadSummary();
    this.loadFeedbacks(0);
    this.checkIfCanGiveFeedback();
  }

  loadSummary() {
    this.feedbackService.getTravelSummary(this.travelId()).subscribe(res => {
      this.summary.set(res);
    });
  }

  loadFeedbacks(page: number) {
    this.loading.set(true);
    this.feedbackService.getTravelFeedbacks(this.travelId(), this.itemsPerPage, page)
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe(res => {
        this.feedbacks.set(res);
        this.page.set(page);
      });
  }

  checkIfCanGiveFeedback() {
    const travelEnded = new IsPastDatePipe().transform(this.endDate());
    if (!travelEnded) {
      return;
    }

    this.bookingService.checkBooking(this.travelId()).subscribe(res => {
      if (res.status == 'COMPLETED') {
        this.canGiveFeedback.set(true);
        this.loadMyFeedback();
      }
    });
  }

  // fill the form with my old feedback, so I can edit it
  loadMyFeedback() {
    this.feedbackService.getMyFeedback(this.travelId()).subscribe(res => {
      if (res) {
        this.myFeedback.set(res);
        this.feedbackForm.patchValue({
          rating: res.rating,
          comment: res.comment
        });
      }
    });
  }

  selectRating(star: number) {
    this.feedbackForm.controls.rating.setValue(star);
  }

  onSubmit() {
    const rating = this.feedbackForm.controls.rating.value ?? 0;
    if (rating < 1) {
      this.toast.show('error', 'Please choose a rating from 1 to 5 stars.');
      return;
    }
    if (this.feedbackForm.invalid || this.isSubmitting()) return;

    this.isSubmitting.set(true);
    this.feedbackService.saveFeedback(this.travelId(), {
      rating: rating,
      comment: this.feedbackForm.controls.comment.value ?? ''
    })
      .pipe(finalize(() => this.isSubmitting.set(false)))
      .subscribe({
        next: res => {
          this.myFeedback.set(res);
          this.toast.show('success', 'Thank you for your feedback.');
          this.loadSummary();
          this.loadFeedbacks(0);
        },
        error: err => {
          throw err
        }
      });
  }
}
