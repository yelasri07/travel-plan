import { Component, computed, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CurrencyPipe, TitleCasePipe } from '@angular/common';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, EMPTY, interval, of, startWith, switchMap, takeWhile, throwError } from 'rxjs';
import { PaymentService } from '../../../../core/services/payment.service';
import { ToastService } from '../../../../core/services/toast.service';
import { Payment } from '../../../../core/interfaces/payment.interface';
import { EntityNameComponent } from '../../../../shared/components/entity-name/entity-name.component';

@Component({
  selector: 'app-payouts',
  standalone: true,
  imports: [ReactiveFormsModule, CurrencyPipe, TitleCasePipe, RouterLink, EntityNameComponent],
  styleUrl: './payouts.component.css',
  templateUrl: './payouts.component.html',
})
export class PayoutsComponent implements OnInit {
  private paymentService = inject(PaymentService);
  private route = inject(ActivatedRoute);
  private toast = inject(ToastService);
  private destroyRef = inject(DestroyRef);

  userProfileId = signal<string | null>(null);
  payment = signal<Payment[] | null>(null);
  loading = signal(true);

  // True both while submitting /withdrawal AND while polling /status === 'PROCESSING'
  isProcessingPayout = signal(false);

  totalEarnings = computed(() => {
    const list = this.payment();
    if (!list || list.length === 0) return 0;
    return list.reduce((sum, item) => sum + Number(item.price || 0), 0);
  });

  payoutForm = new FormGroup({
    email: new FormControl('', [Validators.required, Validators.email]),
  });

  ngOnInit(): void {
    const routeWithId = this.route.snapshot.paramMap.has('id')
      ? this.route
      : this.route.parent;

    routeWithId?.paramMap.subscribe((params) => {
      const profileId = params.get('id');
      if (!profileId) return;

      this.userProfileId.set(profileId);
      this.onFetchUserEarnings();
      this.checkAndPollPayoutStatus();
    });
  }

  private onFetchUserEarnings(): void {
    const userId = this.userProfileId();
    if (!userId) return;

    this.loading.set(true);
    this.paymentService.getUserEarnings(userId).subscribe({
      next: (res) => {
        this.payment.set(res);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.payment.set(null)
      },
    });
  }

  /**
   * Checks /status immediately on page entry (and after submitting a withdrawal).
   * - 404 => No processing payout found -> button stays available.
   * - PROCESSING => Locks button as "Processing..." and polls every 4s until settled.
   */
  private checkAndPollPayoutStatus(): void {
    interval(4000)
      .pipe(
        startWith(0),
        switchMap(() =>
          this.paymentService.checkPayoutStatus().pipe(
            catchError((err) => {
              if (err.status === 404) {
                // Emit a non-PROCESSING status so takeWhile completes the outer interval
                return of({ status: 'NOT_FOUND', message: '' });
              }
              this.isProcessingPayout.set(false);
              this.payoutForm.enable();
              return throwError(() => err);
            })
          )
        ),
        // Stops the interval immediately if status is 'NOT_FOUND', 'COMPLETED', etc.
        takeWhile((res) => res.status === 'PROCESSING', true),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe({
        next: (res) => {
          if (res.status === 'NOT_FOUND') {
            this.isProcessingPayout.set(false);
            this.payoutForm.enable();
            return;
          }

          if (res.status === 'PROCESSING') {
            this.isProcessingPayout.set(true);
            this.payoutForm.disable();
            return;
          }

          // Payout settled (COMPLETED or failed/released)
          this.isProcessingPayout.set(false);
          this.payoutForm.enable();

          if (res.status === 'COMPLETED') {
            this.toast.show('success', 'Payout completed successfully via PayPal!');
          } else {
            this.toast.show('error', `Payout ended with status: ${res.status}. Funds were released.`);
          }

          this.onFetchUserEarnings();
        },
      });
  }

  onWithdraw(): void {
    if (this.isProcessingPayout()) return;

    if (this.payoutForm.invalid) {
      this.payoutForm.markAllAsTouched();
      return;
    }

    if (this.totalEarnings() <= 0) {
      this.toast.show('error', 'No available earnings to withdraw.');
      return;
    }

    this.isProcessingPayout.set(true);
    const email = this.payoutForm.value.email!.trim();
    this.payoutForm.disable();

    this.paymentService.requestWithdrawal(email).subscribe({
      next: () => {
        this.toast.show('success', 'Payout submitted to PayPal! Checking status...');
        this.payoutForm.reset();
        // Start polling /status until PayPal transitions from PROCESSING to COMPLETED/FAILED
        this.checkAndPollPayoutStatus();
      },
      error: (err) => {
        this.isProcessingPayout.set(false);
        this.payoutForm.enable();

        const validationErrors: Record<string, string> | undefined = err.error?.validationErrors;
        if (err.status === 400 && validationErrors?.['email']) {
          this.payoutForm.get('email')?.setErrors({ serverError: validationErrors['email'] });
          this.payoutForm.get('email')?.markAsTouched();
          return;
        }

        // If backend returns 409 (already processing), start polling the active payout
        if (err.status === 409) {
          this.isProcessingPayout.set(true);
          this.payoutForm.disable();
          this.checkAndPollPayoutStatus();
          return;
        }

        throw err;
      },
    });
  }
}