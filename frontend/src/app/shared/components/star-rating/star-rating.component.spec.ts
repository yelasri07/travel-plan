import { ComponentFixture, TestBed } from '@angular/core/testing';
import { StarRatingComponent } from './star-rating.component';

describe('StarRatingComponent', () => {
  let fixture: ComponentFixture<StarRatingComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StarRatingComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(StarRatingComponent);
  });

  it('should always render 5 stars', () => {
    // Arrange
    fixture.componentRef.setInput('rating', 2);

    // Act
    fixture.detectChanges();
    const stars = fixture.nativeElement.querySelectorAll('svg');

    // Assert
    expect(stars.length).toBe(5);
  });

  it('should fill 4 stars when rating is 4.3', () => {
    // Arrange
    fixture.componentRef.setInput('rating', 4.3);

    // Act
    fixture.detectChanges();
    const fullStars = fixture.nativeElement.querySelectorAll('svg.text-warning');

    // Assert
    expect(fullStars.length).toBe(4);
  });

  it('should fill 0 stars when there is no rating', () => {
    // Arrange
    fixture.componentRef.setInput('rating', 0);

    // Act
    fixture.detectChanges();
    const fullStars = fixture.nativeElement.querySelectorAll('svg.text-warning');

    // Assert
    expect(fullStars.length).toBe(0);
  });
});
