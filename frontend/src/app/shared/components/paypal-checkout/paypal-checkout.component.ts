import { AfterViewInit, Component, ElementRef, inject, input, output, signal, ViewChild } from '@angular/core';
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

  private paymentService = inject(PaymentService);
  private toastService = inject(ToastService);

  complete = output();
  travelId = input.required<string>();
  managerId = input.required<string>();

  isLoadingSdk = signal<boolean>(true);
  isCreatingOrder = signal<boolean>(false);
  isCapturingOrder = signal<boolean>(false);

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
          if (this.isCreatingOrder() || this.isCapturingOrder()) {
            throw new Error('Already processing');
          }

          this.isCreatingOrder.set(true);
          try {
            const order = await firstValueFrom(
              this.paymentService.createOrder(this.travelId(), this.managerId())
            );
            return order.id;
          } catch (err) {
            this.toastService.show('error', 'Failed to create PayPal order.');
            throw err;
          } finally {
            // Reset immediately once order ID is handed to PayPal so inline card fields remain clickable
            this.isCreatingOrder.set(false);
          }
        },

        onApprove: async (data) => {
          this.isCapturingOrder.set(true);
          try {
            const result = await firstValueFrom(
              this.paymentService.captureOrder(data.orderID, this.travelId(), this.managerId())
            );

            if (result.status === 'COMPLETED') {
              this.toastService.show('success', 'Payment completed successfully!');
              this.complete.emit();
            } else {
              this.toastService.show('error', 'Payment is not completed yet.');
            }
          } catch (err) {
            this.toastService.show('error', 'Error capturing payment.');
          } finally {
            this.isCapturingOrder.set(false);
          }
        },

        onCancel: () => {
          this.isCreatingOrder.set(false);
          this.isCapturingOrder.set(false);
          this.toastService.show('warning', 'Payment cancelled.');
        },

        onError: () => {
          this.isCreatingOrder.set(false);
          this.isCapturingOrder.set(false);
          this.toastService.show('error', 'Something went wrong with PayPal.');
        },
      }).render(this.paypalButtonContainer.nativeElement);
    } catch (error) {
      this.toastService.show('error', 'Unable to initialize PayPal checkout.');
    } finally {
      this.isLoadingSdk.set(false);
    }
  }
}
