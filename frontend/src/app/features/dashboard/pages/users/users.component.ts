import { Component, HostListener, inject, OnInit, signal } from '@angular/core';
import { TruncatePipe } from '../../../../shared/pipes/truncate-pipe';
import { CreateEditComponent } from '../../../../shared/components/create-edit/create-edit.component';
import { User } from '../../../../core/interfaces/user.interface';
import { Pagination } from '../../../../core/interfaces/pagination.interface';
import { PaginationComponent } from '../../../../shared/components/pagination/pagination.component';
import { ActivatedRoute, Router } from '@angular/router';
import { Confirmable } from '../../../../shared/decorators/confirm.decorator';
import { DateTimePipe } from '../../../../shared/pipes/date-time-pipe';
import { ToastService } from '../../../../core/services/toast.service';
import { AuthService } from '../../../../core/services/auth.service';
import { UserService } from '../../../../core/services/user.service';
import { RoleColorPipe } from '../../../../shared/pipes/role-color.pipe';

@Component({
  imports: [TruncatePipe, CreateEditComponent, PaginationComponent, DateTimePipe, RoleColorPipe],
  selector: 'app-users',
  styleUrl: './users.component.css',
  templateUrl: './users.component.html',
})
export class UsersComponent implements OnInit {
  private userService = inject(UserService)
  private route = inject(ActivatedRoute);
  private toast = inject(ToastService)
  authService = inject(AuthService)
  
  isVisibleCreateUserDialog = signal(false);
  user = signal<User | null>(null)

  activeDropDownId = signal<string | null>(null)
  data = signal<Pagination<User> | null>(null);
  page = signal(0);
  itemsPerPage = signal(10);

  ngOnInit(): void {
    const pageParam = Number(this.route.snapshot.queryParamMap.get('page'));

    this.page.set(
      Number.isInteger(pageParam) && pageParam >= 1
        ? pageParam - 1
        : 0
    );

    this.onFetchUsers()
  }

  onFetchUsers() {
    this.userService.getUsers(this.itemsPerPage(), this.page()).subscribe(res => {
      this.data.set(res)
      if (this.page() >= this.data()?.totalPages!) {
        this.pageChange(this.data()?.totalPages! - 1)
      }
    })
  }

  showCreateUserDialog(event: Event) {
    this.user.set(null)
    event.stopPropagation()
    this.isVisibleCreateUserDialog.set(true)
  }

  pageChange(newPage: number) {
    this.page.set(newPage);
    this.onFetchUsers()
  }

  onUpdateUser(user: User) {
    this.user.set(user);
    this.isVisibleCreateUserDialog.set(true)
  }

  @Confirmable()
  onDeleteUser(userId: string) {
    this.userService.deleteUser(userId).subscribe(res => {
      this.data.set({
        ...this.data()!,
        totalElements: this.data()?.totalElements! - 1,
        content: this.data()?.content.filter(d => d.id != userId)!
      })
      this.toast.show('success', 'User deleted successfully.')
    })
  }

  showOptions(event: Event, userId: string) {
    event.stopPropagation()
    if (userId == this.activeDropDownId()) {
      this.activeDropDownId.set(null)
    } else {
      this.activeDropDownId.set(userId)
    }
  }

  @HostListener('document:click')
  hideOptions() {
    this.activeDropDownId.set(null)
  }

}
