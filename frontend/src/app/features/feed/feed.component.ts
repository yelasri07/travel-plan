import { Component, inject, OnInit, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { Travel } from '../../core/interfaces/travel.interface';
import { RecommendationService } from '../../core/services/recommendation.service';
import { TravelCardComponent } from '../../shared/components/travel-card/travel-card.component';

@Component({
  imports: [TravelCardComponent],
  selector: 'app-feed',
  styleUrl: './feed.component.css',
  templateUrl: './feed.component.html',
})
export class FeedComponent implements OnInit {
  private recommendationService = inject(RecommendationService);

  recommendations = signal<Travel[]>([]);
  loading = signal<boolean>(true);

  // true when the recommendation-service does not answer
  failed = signal<boolean>(false);

  ngOnInit(): void {
    this.loadRecommendations();
  }

  loadRecommendations() {
    this.loading.set(true);
    this.failed.set(false);

    this.recommendationService.getMyRecommendations()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: res => {
          this.recommendations.set(res);
        },
        // we do not throw the error (no red toast):
        // the page shows a message and the rest of the app still works
        error: () => {
          this.failed.set(true);
        }
      });
  }
}
