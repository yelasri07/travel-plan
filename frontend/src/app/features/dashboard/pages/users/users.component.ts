import { Component, signal } from '@angular/core';
import { TruncatePipe } from '../../../../shared/pipes/truncate-pipe';
import { CreateEditComponent } from '../../../../shared/components/create-edit/create-edit.component';

@Component({
  imports: [TruncatePipe, CreateEditComponent],
  selector: 'app-users',
  styleUrl: './users.component.css',
  templateUrl: './users.component.html',
})
export class UsersComponent {

  isVisibleCreateUserDialog = signal(false);

  showCreateUserDialog(event: Event) {
    event.stopPropagation()
    this.isVisibleCreateUserDialog.set(true)
  }

}
