import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { NotFoundComponent } from '../../shared/components/not-found/not-found.component';
import { UserService } from '../../core/services/user.service';
import { User } from '../../core/interfaces/user.interface';
import { ProfileHeaderComponent } from '../../shared/components/profile-header/profile-header.component';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { Confirmable } from '../../shared/decorators/confirm.decorator';
import { ReportService } from '../../core/services/report.service';
import { ReportButtonComponent } from '../../shared/components/report-button/report-button.component';
import { ReportTargetType } from '../../core/interfaces/report.interface';

export type ProfileTab = 'travels' | 'statistics';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [NotFoundComponent, ProfileHeaderComponent, RouterOutlet, RouterLinkActive, RouterLink, ReportButtonComponent],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.css',
})
export class ProfileComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private userService = inject(UserService);
  private authService = inject(AuthService)
  private reportService = inject(ReportService);
  private toast = inject(ToastService);
  private router = inject(Router);

  notFoundProfile = signal('');
  userProfile = signal<User | null>(null);
  currentUser = this.authService.currentUser
  reportTargetType = signal<ReportTargetType>('TRAVELER');
  reportCount = signal<number | null>(null);

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      this.notFoundProfile.set('')
      const profileId = params.get('id');
      if (!profileId) {
        this.notFoundProfile.set('Whoops! profile not found');
        return;
      }

      this.fetchUser(profileId);
    });
  }

  @Confirmable('Delete my account', 'Your account, bookings, feedback and reports will be deleted forever. Payment records are kept for accounting. Continue?')
  onDeleteAccount() {
    this.userService.deleteMyAccount().subscribe(() => {
      this.authService.clearToken();
      this.authService.setCurrentUser(null);
      this.toast.show('success', 'Your account was deleted.');
      this.router.navigateByUrl('/auth/sign-in');
    });
  }

  private fetchUser(userId: string): void {
    this.userService.getUser(userId).subscribe({
      next: (res) => {
        this.userProfile.set(res);
        this.reportCount.set(null);

        if (res.role === 'TRAVEL_MANAGER') {
          this.reportTargetType.set('MANAGER');
          this.reportService.getTargetReportCount('MANAGER', res.id).subscribe({
            next: r => this.reportCount.set(r.count),
            error: () => this.reportCount.set(null)
          });
        } else if (res.role === 'TRAVELER') {
          this.reportTargetType.set('TRAVELER');
        }
      },
      error: (err) => {
        if (err.status === 404) {
          this.notFoundProfile.set(err.error?.message || 'Profile not found');
        }
        throw err;
      },
    });
  }
}