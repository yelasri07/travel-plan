import { Component, inject, input, OnInit, signal } from '@angular/core';
import { PaypalCheckoutComponent } from "../paypal-checkout/paypal-checkout.component";
import { BookingService, bookingStatus } from '../../../core/services/booking.service';
import { ToastService } from '../../../core/services/toast.service';

@Component({
  imports: [PaypalCheckoutComponent],
  selector: 'app-booking-travel',
  styleUrl: './booking-travel.component.css',
  templateUrl: './booking-travel.component.html',
})
export class BookingTravelComponent implements OnInit {
  private bookingService = inject(BookingService)
  private toast = inject(ToastService)

  travelId = input.required<string>()
  bookingStatus = signal<bookingStatus>("");

  ngOnInit(): void {
    this.bookingService.checkBooking(this.travelId()).subscribe({
      next: res => {
        this.bookingStatus.set(res.status)
      }
    })
  }

  onBooking() {
    this.bookingService.submitBooking(this.travelId()!).subscribe(res => {
      this.toast.show('success', res.message)
      this.bookingStatus.set('PENDING')
    })
  }

  onComplete() {
    this.bookingStatus.set('COMPLETED')
  }

}
