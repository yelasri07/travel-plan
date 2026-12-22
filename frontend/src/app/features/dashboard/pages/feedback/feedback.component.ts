import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FeedbackService } from '../../../../core/services/feedback.service';
import { Feedback } from '../../../../core/interfaces/feedback.interface';
import { Pagination } from '../../../../core/interfaces/pagination.interface';
import { PaginationComponent } from '../../../../shared/components/pagination/pagination.component';
import { StarRatingComponent } from '../../../../shared/components/star-rating/star-rating.component';
import { EntityNameComponent } from '../../../../shared/components/entity-name/entity-name.component';
import { DateTimePipe } from '../../../../shared/pipes/date-time-pipe';

@Component({
  selector: 'app-feedback',
  standalone: true,
  imports: [RouterLink, PaginationComponent, StarRatingComponent, EntityNameComponent, DateTimePipe],
  templateUrl: './feedback.component.html',
})
export class FeedbackComponent implements OnInit {
  private feedbackService = inject(FeedbackService);

  data = signal<Pagination<Feedback> | null>(null);
  loading = signal(true);
  page = signal(0);
  itemsPerPage = 10;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.feedbackService.getAdminFeedbacks(this.itemsPerPage, this.page()).subscribe({
      next: res => {
        this.data.set(res);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  pageChange(newPage: number): void {
    this.page.set(newPage);
    this.load();
  }
}
