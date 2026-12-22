import { Component, inject, input, OnChanges, signal } from '@angular/core';
import { TravelService } from '../../../core/services/travel.service';
import { UserService } from '../../../core/services/user.service';

// Shows the name of a user or the title of a travel instead of its id.
// Example: <app-entity-name type="TRAVEL" [id]="feedback.travel_id" />
@Component({
  selector: 'app-entity-name',
  standalone: true,
  template: '{{ name() }}',
  styles: ':host { word-break: normal; }',
})
export class EntityNameComponent implements OnChanges {
  private userService = inject(UserService);
  private travelService = inject(TravelService);

  // MANAGER and TRAVELER are users too (they are the target types of the reports)
  type = input.required<'USER' | 'MANAGER' | 'TRAVELER' | 'TRAVEL'>();
  id = input.required<string>();

  name = signal('...');

  ngOnChanges(): void {
    if (this.type() === 'TRAVEL') {
      this.travelService.getTravel(this.id()).subscribe({
        next: travel => this.name.set(travel.title),
        error: err => this.name.set(err.status === 404 ? 'Deleted travel' : this.id())
      });
    } else {
      this.userService.getUser(this.id()).subscribe({
        next: user => this.name.set(user.username),
        error: err => this.name.set(err.status === 404 ? 'Deleted user' : this.id())
      });
    }
  }
}
