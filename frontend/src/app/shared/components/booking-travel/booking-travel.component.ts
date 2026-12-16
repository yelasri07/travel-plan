import { Component, inject, input, OnInit, signal } from '@angular/core';
import { PaypalCheckoutComponent } from "../paypal-checkout/paypal-checkout.component";
import { BookingService, bookingStatus } from '../../../core/services/booking.service';
import { ToastService } from '../../../core/services/toast.service';
import { finalize } from 'rxjs';

@Component({
  imports: [PaypalCheckoutComponent],
  selector: 'app-booking-travel',
  styleUrl: './booking-travel.component.css',
  templateUrl: './booking-travel.component.html',
})
export class BookingTravelComponent implements OnInit {
  private bookingService = inject(BookingService);
  private toast = inject(ToastService);

  travelId = input.required<string>();
  managerId = input.required<string>();
  bookingStatus = signal<bookingStatus>("");

  isCheckingStatus = signal<boolean>(true);
  isBooking = signal<boolean>(false);
  isCanceling = signal(false);

  ngOnInit(): void {
    this.bookingService.checkBooking(this.travelId())
      .pipe(finalize(() => this.isCheckingStatus.set(false)))
      .subscribe({
        next: res => {
          this.bookingStatus.set(res.status);
        },
        error: () => {
          this.toast.show('error', 'Failed to check booking status.');
        }
      });
  }

  onBooking() {
    if (this.isBooking()) return; // Guard against double clicks

    this.isBooking.set(true);
    this.bookingService.submitBooking(this.travelId())
      .pipe(finalize(() => this.isBooking.set(false)))
      .subscribe({
        next: res => {
          this.toast.show('success', res.message);
          this.bookingStatus.set('PENDING');
        },
        error: (err) => {
          throw err
        }
      });
  }

  onComplete() {
    this.bookingStatus.set('COMPLETED');
  }

  onCancelBooking(): void {
    if (this.isCanceling()) return;

    this.isCanceling.set(true);

    this.bookingService.cancelBooking(this.travelId()).subscribe({
      next: () => {
        this.isCanceling.set(false);
        this.bookingStatus.set("");
        this.toast.show('success', 'Booking canceled successfully.');
      },
      error: (err) => {
        this.isCanceling.set(false);
        throw err;
      },
    });
  }
}
