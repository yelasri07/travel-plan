import { Component, inject, OnInit, signal } from '@angular/core';
import { CurrencyPipe, KeyValuePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { catchError, of } from 'rxjs';
import { PaymentService } from '../../../../core/services/payment.service';
import { EntityNameComponent } from '../../../../shared/components/entity-name/entity-name.component';

@Component({
  selector: 'app-payments',
  standalone: true,
  imports: [CurrencyPipe, KeyValuePipe, RouterLink, EntityNameComponent],
  templateUrl: './payments.component.html',
})
export class PaymentsComponent implements OnInit {
  private paymentService = inject(PaymentService);

  loading = signal(true);
  stats = signal<{
    total_income: number,
    completed_count: number,
    refunded_count: number,
    monthly_income: Record<string, number>,
    income_by_manager: Record<string, number>
  } | null>(null);

  ngOnInit(): void {
    this.paymentService.getAdminPaymentStats().pipe(catchError(() => of(null))).subscribe({
      next: stats => {
        this.stats.set(stats);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }
}
