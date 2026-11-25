import { Component, inject, OnInit, signal } from '@angular/core';
import { DatePipe, TitleCasePipe } from '@angular/common';
import { ActivatedRoute, RouterOutlet } from '@angular/router';
import { NotFoundComponent } from '../../shared/components/not-found/not-found.component';
import { UserService } from '../../core/services/user.service';
import { User } from '../../core/interfaces/user.interface';
import { ProfileHeaderComponent } from '../../shared/components/profile-header/profile-header.component';

export type ProfileTab = 'travels' | 'statistics';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [NotFoundComponent, DatePipe, ProfileHeaderComponent, RouterOutlet],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.css',
})
export class ProfileComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private userService = inject(UserService);

  notFoundProfile = signal('');
  userProfile = signal<User | null>(null);
  activeTab = signal<ProfileTab>('travels');

  // Placeholder data for the right-hand views (replace with your Travel/Booking service calls)
  travels = signal([
    {
      id: 'TRV-101',
      title: 'Alpine Mountain Expedition',
      destination: 'Chamonix, France',
      date: '2026-12-14',
      status: 'Upcoming',
      price: 1250,
      image: 'https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=800&q=80',
    },
    {
      id: 'TRV-098',
      title: 'Mediterranean Coastal Escape',
      destination: 'Amalfi Coast, Italy',
      date: '2026-08-22',
      status: 'Completed',
      price: 980,
      image: 'https://images.unsplash.com/photo-1533105079780-92b9be482077?auto=format&fit=crop&w=800&q=80',
    },
    {
      id: 'TRV-084',
      title: 'Sahara Desert & Atlas Trek',
      destination: 'Merzouga, Morocco',
      date: '2026-04-10',
      status: 'Completed',
      price: 640,
      image: 'https://images.unsplash.com/photo-1509316785289-025f5b846b35?auto=format&fit=crop&w=800&q=80',
    },
  ]);

  stats = signal({
    totalTravels: 14,
    countriesVisited: 8,
    totalSpent: 8420,
    averageRating: 4.8,
    reviewsCount: 32,
  });

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      const profileId = params.get('id');
      if (!profileId) {
        this.notFoundProfile.set('Whoops! profile not found');
        return;
      }

      this.fetchUser(profileId);
    });
  }

  setTab(tab: ProfileTab): void {
    this.activeTab.set(tab);
  }

  private fetchUser(userId: string): void {
    this.userService.getUser(userId).subscribe({
      next: (res) => {
        this.userProfile.set(res);
        console.log(this.userProfile());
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