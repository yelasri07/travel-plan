import { Component, EventEmitter, inject, Input, input, Output } from '@angular/core';
import { Pagination } from '../../../core/interfaces/pagination.interface';
import { User } from '../../../core/interfaces/user.interface';
import { ActivatedRoute, Router } from '@angular/router';

@Component({
  imports: [],
  selector: 'app-pagination',
  styleUrl: './pagination.component.css',
  templateUrl: './pagination.component.html',
})
export class PaginationComponent {
  private router = inject(Router)
  private route = inject(ActivatedRoute)

  @Input() currentPage: number = 0
  @Input() totalPages: number = 0;
  @Input() totalElements: number = 0;

  @Output() pageChange = new EventEmitter<number>();

  get visiblePages(): number[] {
    const total = this.totalPages;
    const current = this.currentPage;

    if (total <= 5) {
      return Array.from({ length: total }, (_, i) => i);
    }

    if (current <= 2) {
      return [0, 1, 2, -1, total - 1];
    }

    if (current >= total - 3) {
      return [0, -1, total - 3, total - 2, total - 1];
    }

    return [0, -1, current - 1, current, current + 1, -1, total - 1];
  }

  goToPage(page: number) {
    if (page >= 0 && page < this.totalPages && page !== this.currentPage) {
      this.pageChange.emit(page);

      this.router.navigate([], {
        relativeTo: this.route,
        queryParams: {
          page: page + 1,
        },
        queryParamsHandling: 'merge',
      });
    }
  }

}
