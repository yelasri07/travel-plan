import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { TravelFeedbackComponent } from './travel-feedback.component';
import { FeedbackService } from '../../../core/services/feedback.service';
import { BookingService } from '../../../core/services/booking.service';
import { Feedback } from '../../../core/interfaces/feedback.interface';

const yesterday = new Date(Date.now() - 24 * 60 * 60 * 1000);
const tomorrow = new Date(Date.now() + 24 * 60 * 60 * 1000);

const emptyPage = {
  content: [], empty: true, first: true, last: true, number: 0,
  numberOfElements: 0, size: 5, totalElements: 0, totalPages: 0
};

const oldFeedback: Feedback = {
  id: 'feedback-1', travel_id: 'travel-1', user_id: 'user-1', username: 'hamza',
  manager_id: 'manager-1', rating: 3, comment: 'Good trip',
  created_at: yesterday, updated_at: yesterday
};

describe('TravelFeedbackComponent', () => {
  let fixture: ComponentFixture<TravelFeedbackComponent>;
  let component: TravelFeedbackComponent;
  let feedbackService: any;
  let bookingService: any;

  // creates the component with a travel end date and a booking status
  async function setup(endDate: Date, bookingStatus: string, myFeedback: Feedback | null = null) {
    feedbackService = {
      getTravelSummary: vi.fn(() => of({ average_rating: 0, count: 0 })),
      getTravelFeedbacks: vi.fn(() => of(emptyPage)),
      getMyFeedback: vi.fn(() => of(myFeedback)),
      saveFeedback: vi.fn(() => of(oldFeedback)),
    };
    bookingService = {
      checkBooking: vi.fn(() => of({ status: bookingStatus })),
    };

    await TestBed.configureTestingModule({
      imports: [TravelFeedbackComponent],
      providers: [
        provideRouter([]),
        { provide: FeedbackService, useValue: feedbackService },
        { provide: BookingService, useValue: bookingService },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(TravelFeedbackComponent);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('travelId', 'travel-1');
    fixture.componentRef.setInput('endDate', endDate);
    fixture.detectChanges();
  }

  it('should not show the form when the travel did not end yet', async () => {
    // Arrange
    await setup(tomorrow, 'COMPLETED');

    // Act
    const form = fixture.nativeElement.querySelector('form');

    // Assert
    expect(form).toBeNull();
    expect(bookingService.checkBooking).not.toHaveBeenCalled();
  });

  it('should show the form when the travel ended and the booking is completed', async () => {
    // Arrange
    await setup(yesterday, 'COMPLETED');

    // Act
    const form = fixture.nativeElement.querySelector('form');

    // Assert
    expect(form).not.toBeNull();
  });

  it('should not show the form when the user did not book the travel', async () => {
    // Arrange
    await setup(yesterday, '');

    // Act
    const form = fixture.nativeElement.querySelector('form');

    // Assert
    expect(form).toBeNull();
  });

  it('should fill the form with my old feedback', async () => {
    // Arrange
    await setup(yesterday, 'COMPLETED', oldFeedback);

    // Act
    const value = component.feedbackForm.value;

    // Assert
    expect(value.rating).toBe(3);
    expect(value.comment).toBe('Good trip');
  });

  it('should not send the feedback when no star is chosen', async () => {
    // Arrange
    await setup(yesterday, 'COMPLETED');

    // Act
    component.onSubmit();

    // Assert
    expect(feedbackService.saveFeedback).not.toHaveBeenCalled();
  });

  it('should send the rating and the comment', async () => {
    // Arrange
    await setup(yesterday, 'COMPLETED');
    component.selectRating(5);
    component.feedbackForm.controls.comment.setValue('Amazing');

    // Act
    component.onSubmit();

    // Assert
    expect(feedbackService.saveFeedback).toHaveBeenCalledWith('travel-1', { rating: 5, comment: 'Amazing' });
  });

  it('should show "No reviews yet" when the list is empty', async () => {
    // Arrange
    await setup(yesterday, '');

    // Act
    const text = fixture.nativeElement.textContent;

    // Assert
    expect(text).toContain('No reviews yet');
  });
});
