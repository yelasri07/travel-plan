import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { NotFoundComponent } from '../../shared/components/not-found/not-found.component';
import { UserService } from '../../core/services/user.service';
import { User } from '../../core/interfaces/user.interface';

@Component({
  imports: [NotFoundComponent],
  selector: 'app-profile',
  styleUrl: './profile.component.css',
  templateUrl: './profile.component.html',
})
export class ProfileComponent implements OnInit {
  private route = inject(ActivatedRoute)
  private userService = inject(UserService)

  notFoundProfile = signal('');
  userProfile = signal<User | null>(null);

  ngOnInit(): void {
    this.route.paramMap.subscribe(params => {
      const profileId = params.get('id')
      if (!profileId) {
        this.notFoundProfile.set('Whoops! profile not found')
        return;
      }

      this.fetchUser(profileId);
    })
  }

  private fetchUser(userId: string) {
    this.userService.getUser(userId).subscribe({
      next: res => {
        this.userProfile.set(res)
      },
      error: err => {
        if (err.status == 404) {
          this.notFoundProfile.set(err.error.message)
        }

        throw err
      }
    })
  }

}
