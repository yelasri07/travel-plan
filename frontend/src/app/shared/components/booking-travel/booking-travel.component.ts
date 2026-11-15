import { Component, inject, input, signal } from '@angular/core';
import { PaypalCheckoutComponent } from "../paypal-checkout/paypal-checkout.component";
import { BookingService } from '../../../core/services/booking.service';
import { ToastService } from '../../../core/services/toast.service';

@Component({
  imports: [PaypalCheckoutComponent],
  selector: 'app-booking-travel',
  styleUrl: './booking-travel.component.css',
  templateUrl: './booking-travel.component.html',
})
export class BookingTravelComponent {
  private bookingService = inject(BookingService)
  private toast = inject(ToastService)

  travelId = input<string | null>(null)
  isBooked = signal(false)

  onBooking() {
    this.bookingService.submitBooking(this.travelId()!).subscribe(res => {
      this.toast.show('success', res.message)
      this.isBooked.set(true)
    })
  }

}
