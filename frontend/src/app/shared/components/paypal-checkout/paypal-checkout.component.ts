import { AfterViewInit, Component, ElementRef, inject, input, output, ViewChild } from '@angular/core';
import { PaymentService } from '../../../core/services/payment.service';
import { loadScript } from '@paypal/paypal-js';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../core/environments/environment';
import { ToastService } from '../../../core/services/toast.service';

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
  private toastService = inject(ToastService)

  complete = output();

  travelId = input.required<string>()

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
            this.paymentService.createOrder(this.travelId())
          );

          return order.id;
        },

        onApprove: async (data) => {
          const result = await firstValueFrom(
            this.paymentService.captureOrder(data.orderID, this.travelId()!)
          );

          if (result.status === 'COMPLETED') {
            this.toastService.show('success', 'Payment completed successfully!')
            this.complete.emit()
          } else {
            this.toastService.show('error', 'Payment is not completed yet.')
          }
        },

        onCancel: () => {
          this.toastService.show('warning', 'Payment cancelled.')
        },

        onError: (error) => {
          this.toastService.show('error', 'Something went wrong with PayPal.')
        }

      }).render(this.paypalButtonContainer.nativeElement);

    } catch (error) {
      this.toastService.show('error', 'Unable to initialize PayPal checkout.')
    }

  }

}
