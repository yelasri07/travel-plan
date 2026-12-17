import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { FeedComponent } from './feed.component';
import { RecommendationService } from '../../core/services/recommendation.service';
import { Travel } from '../../core/interfaces/travel.interface';

function travel(id: string): Travel {
  return {
    id: id, title: 'Trip ' + id, description: 'desc', start_date: new Date('2027-05-01'),
    end_date: new Date('2027-05-05'), price: '500', transportation_details: '',
    destinations: [], activities: [], user_id: 'manager-1', created_at: new Date(),
    updated_at: new Date(), media_url: [], status: 'UPCOMING'
  };
}

describe('FeedComponent', () => {
  let fixture: ComponentFixture<FeedComponent>;
  let component: FeedComponent;
  let recommendationService: any;

  // creates the component with a fake answer from the recommendation-service
  async function setup(answer: any) {
    recommendationService = {
      getMyRecommendations: vi.fn(() => answer),
    };

    await TestBed.configureTestingModule({
      imports: [FeedComponent],
      providers: [
        provideRouter([]),
        { provide: RecommendationService, useValue: recommendationService },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(FeedComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  it('should show one card per recommended travel', async () => {
    // Arrange
    await setup(of([travel('1'), travel('2')]));

    // Act
    const cards = fixture.nativeElement.querySelectorAll('article');

    // Assert
    expect(cards.length).toBe(2);
    expect(fixture.nativeElement.textContent).toContain('Trip 1');
  });

  it('should show the empty message when there is no recommendation', async () => {
    // Arrange
    await setup(of([]));

    // Act
    const text = fixture.nativeElement.textContent;

    // Assert
    expect(text).toContain('No recommendations yet');
  });

  it('should show a message (not crash) when the service is down', async () => {
    // Arrange
    await setup(throwError(() => ({ status: 503 })));

    // Act
    const text = fixture.nativeElement.textContent;

    // Assert
    expect(component.failed()).toBe(true);
    expect(text).toContain('Recommendations are not available right now');
  });

  it('should load again when clicking "Try again"', async () => {
    // Arrange
    await setup(throwError(() => ({ status: 503 })));
    const button: HTMLButtonElement = fixture.nativeElement.querySelector('button');

    // Act
    button.click();

    // Assert
    expect(recommendationService.getMyRecommendations).toHaveBeenCalledTimes(2);
  });
});
