import { Component, inject, input, OnInit, signal } from '@angular/core';
import { PaypalCheckoutComponent } from "../paypal-checkout/paypal-checkout.component";
import { BookingService } from '../../../core/services/booking.service';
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
  isBooked = signal(false)

  ngOnInit(): void {
    this.bookingService.checkBooking(this.travelId()).subscribe({
      error: () => {
        this.isBooked.set(true)
      }
    })
  }

  onBooking() {
    this.bookingService.submitBooking(this.travelId()!).subscribe(res => {
      this.toast.show('success', res.message)
      this.isBooked.set(true)
    })
  }

}
