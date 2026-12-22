import { Component, inject, OnInit, signal } from '@angular/core';
import { CurrencyPipe, KeyValuePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { catchError, of } from 'rxjs';
import { PaymentService } from '../../../../core/services/payment.service';
import { UserService } from '../../../../core/services/user.service';
import { User } from '../../../../core/interfaces/user.interface';

@Component({
  selector: 'app-payments',
  standalone: true,
  imports: [CurrencyPipe, KeyValuePipe, RouterLink],
  templateUrl: './payments.component.html',
})
export class PaymentsComponent implements OnInit {
  private paymentService = inject(PaymentService);
  private userService = inject(UserService);

  loading = signal(true);
  stats = signal<{
    total_income: number,
    completed_count: number,
    refunded_count: number,
    monthly_income: Record<string, number>,
    income_by_manager: Record<string, number>
  } | null>(null);
  usersById = signal<Record<string, User>>({});

  ngOnInit(): void {
    this.userService.getUsers(1000, 0).pipe(catchError(() => of(null))).subscribe(users => {
      const map: Record<string, User> = {};
      users?.content.forEach(user => map[user.id] = user);
      this.usersById.set(map);
    });

    this.paymentService.getAdminPaymentStats().pipe(catchError(() => of(null))).subscribe({
      next: stats => {
        this.stats.set(stats);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  managerName(userId: string): string {
    return this.usersById()[userId]?.username ?? userId;
  }
}
