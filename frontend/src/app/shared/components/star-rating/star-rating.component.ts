import { Component, input } from '@angular/core';

@Component({
  imports: [],
  selector: 'app-star-rating',
  styleUrl: './star-rating.component.css',
  templateUrl: './star-rating.component.html',
})
export class StarRatingComponent {
  // a number from 0 to 5, for example 4.3
  rating = input<number>(0);

  stars = [1, 2, 3, 4, 5];

  // 4.3 -> 4 full stars, 4.6 -> 5 full stars
  isFull(star: number): boolean {
    return star <= Math.round(this.rating());
  }
}
