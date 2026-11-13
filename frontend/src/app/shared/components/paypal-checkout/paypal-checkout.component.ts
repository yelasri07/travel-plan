import { AfterViewInit, Component, ElementRef, inject, input, ViewChild } from '@angular/core';
import { PaymentService } from '../../../core/services/payment.service';
import { loadScript } from '@paypal/paypal-js';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../core/environments/environment';

@Component({
  imports: [],
  selector: 'app-paypal-checkout',
  styleUrl: './paypal-checkout.component.css',
  templateUrl: './paypal-checkout.component.html',
})
export class PaypalCheckoutComponent implements AfterViewInit {
  @ViewChild('paypalButtonContainer')
  paypalButtonContainer!: ElementRef<HTMLDivElement>;

  private paymentService = inject(PaymentService)

  bookingId = input.required<string>()

  paymentMessage = '';

  async ngAfterViewInit() {
    try {
      const paypal = await loadScript({
        clientId: environment.paypal_client_id,
        currency: 'USD',
        intent: 'capture',
        components: 'buttons',
      });

      if (!paypal) {
        throw new Error('PayPal SDK failed to load');
      }

      await paypal.Buttons!({

        createOrder: async () => {
          const order = await firstValueFrom(
            this.paymentService.createOrder(this.bookingId())
          );

          return order.id;
        },

        onApprove: async (data) => {
          this.paymentMessage = 'Processing payment...';

          const result = await firstValueFrom(
            this.paymentService.captureOrder(data.orderID)
          );

          if (result.status === 'COMPLETED') {
            this.paymentMessage = 'Payment completed successfully!';
          } else {
            this.paymentMessage = 'Payment is not completed yet.';
          }
        },

        onCancel: () => {
          this.paymentMessage = 'Payment cancelled.';
        },

        onError: (error) => {
          this.paymentMessage = 'Something went wrong with PayPal.';
        }

      }).render(this.paypalButtonContainer.nativeElement);

    } catch (error) {
      this.paymentMessage = 'Unable to initialize PayPal checkout.';
    }

  }

}
