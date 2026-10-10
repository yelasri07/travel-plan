import { Component, EventEmitter, Input, input, Output } from '@angular/core';
import { Pagination } from '../../../core/interfaces/pagination.interface';
import { User } from '../../../core/interfaces/user.interface';

@Component({
  imports: [],
  selector: 'app-pagination',
  styleUrl: './pagination.component.css',
  templateUrl: './pagination.component.html',
})
export class PaginationComponent {

  @Input() currentPage: number = 0
  @Input() totalPages: number = 0;
  @Input() totalElements: number = 0;
  @Input() pageSize: number = 10;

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

  get startIndex(): number {
    return this.totalElements === 0 ? 0 : (this.currentPage * this.pageSize) + 1;
  }

  get endIndex(): number {
    return Math.min((this.currentPage + 1) * this.pageSize, this.totalElements);
  }

  goToPage(page: number) {
    if (page >= 0 && page < this.totalPages && page !== this.currentPage) {
      this.pageChange.emit(page);
    }
  }

}
