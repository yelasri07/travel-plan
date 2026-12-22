import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { StatisticsComponent } from './statistics.component';
import { UserService } from '../../../../core/services/user.service';
import { AuthService } from '../../../../core/services/auth.service';
import { BookingService } from '../../../../core/services/booking.service';
import { PaymentService } from '../../../../core/services/payment.service';
import { FeedbackService } from '../../../../core/services/feedback.service';
import { ReportService } from '../../../../core/services/report.service';
import { TravelService } from '../../../../core/services/travel.service';

const ONE_DAY = 24 * 60 * 60 * 1000;

describe('StatisticsComponent', () => {
  const user = { id: 'user-1', username: 'test', role: 'TRAVELER' };
  const params = convertToParamMap({ id: 'user-1' });

  const bookings = [
    { id: '1', travel_id: 'past', status: 'COMPLETED' },
    { id: '2', travel_id: 'upcoming', status: 'COMPLETED' },
    { id: '3', travel_id: 'past', status: 'CANCLED' },
    { id: '4', travel_id: 'deleted', status: 'COMPLETED' },
  ];

  // answers like the API: one finished travel, one upcoming travel, the others do not exist
  function getTravel(id: string) {
    if (id === 'past') return of({ title: 'Past trip', end_date: new Date(Date.now() - ONE_DAY) });
    if (id === 'upcoming') return of({ title: 'Next trip', end_date: new Date(Date.now() + ONE_DAY) });
    return throwError(() => ({ status: 404 }));
  }

  it('should count only the finished trips as past trips', async () => {
    // Arrange
    await TestBed.configureTestingModule({
      imports: [StatisticsComponent],
      providers: [
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: params }, paramMap: of(params) } },
        { provide: UserService, useValue: { getUser: () => of(user) } },
        { provide: AuthService, useValue: { currentUser: () => user } },
        { provide: BookingService, useValue: { getMyBookings: () => of(bookings) } },
        { provide: PaymentService, useValue: { getMyPaymentStats: () => of(null) } },
        { provide: FeedbackService, useValue: { getUserFeedbacks: () => of(null) } },
        { provide: ReportService, useValue: { getMyReports: () => of(null) } },
        { provide: TravelService, useValue: { getTravel } },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(StatisticsComponent);

    // Act
    fixture.detectChanges();
    const component = fixture.componentInstance;

    // Assert
    expect(component.pastTripsCount()).toBe(1);
    expect(component.cancelledCount()).toBe(1);
    expect(component.tripHistory().map(trip => component.tripStatus(trip)))
      .toEqual(['Completed', 'Upcoming', 'Cancelled', 'Travel deleted']);
  });
});
