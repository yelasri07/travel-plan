import { Component, inject, OnInit, signal } from '@angular/core';
import { TruncatePipe } from '../../../../shared/pipes/truncate-pipe';
import { CreateEditComponent } from '../../../../shared/components/create-edit/create-edit.component';
import { DashboardService } from '../../services/dashboard.service';
import { User } from '../../../../core/interfaces/user.interface';
import { Pagination } from '../../../../core/interfaces/pagination.interface';
import { PaginationComponent } from '../../../../shared/components/pagination/pagination.component';

@Component({
  imports: [TruncatePipe, CreateEditComponent, PaginationComponent],
  selector: 'app-users',
  styleUrl: './users.component.css',
  templateUrl: './users.component.html',
})
export class UsersComponent implements OnInit {
  private dashboardService = inject(DashboardService)

  isVisibleCreateUserDialog = signal(false);

  data = signal<Pagination<User> | null>(null);
  page: number = 1;
  // itemsPerPage: number = 10;

  ngOnInit(): void {
    this.dashboardService.getUsers().subscribe(res => {
      this.data.set(res)
      console.log(this.data());
    })
  }

  showCreateUserDialog(event: Event) {
    event.stopPropagation()
    this.isVisibleCreateUserDialog.set(true)
  }

}
