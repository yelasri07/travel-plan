import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ManagerRankingService } from './manager-ranking.service';
import { ManagerRanking } from '../interfaces/manager-ranking.interface';
import { BookingService } from './booking.service';
import { FeedbackService } from './feedback.service';
import { PaymentService } from './payment.service';
import { ReportService } from './report.service';
import { TravelService } from './travel.service';
import { UserService } from './user.service';

describe('ManagerRankingService', () => {
  it('should calculate the score of each manager and put the best one first', () => {
    // Arrange: "best" has the maximum everywhere, "reported" has half of the income and 2 reports
    const users = [
      { id: 'reported', username: 'reported', role: 'TRAVEL_MANAGER' },
      { id: 'best', username: 'best', role: 'TRAVEL_MANAGER' },
      { id: 'traveler', username: 'traveler', role: 'TRAVELER' },
    ];
    const travels = [{ id: 'travel-1', user_id: 'best' }];
    const reports = [{ target_id: 'reported' }, { target_id: 'reported' }];
    const feedbacks = [
      { manager_id: 'best', average_rating: 5, count: 3 },
      { manager_id: 'reported', average_rating: 2.5, count: 1 },
    ];
    TestBed.configureTestingModule({
      providers: [
        { provide: UserService, useValue: { getUsers: () => of({ content: users }) } },
        { provide: TravelService, useValue: { getTravels: () => of({ content: travels }), getStats: () => of({ by_manager: { best: 1 } }) } },
        { provide: ReportService, useValue: { getAdminReports: () => of({ content: reports }) } },
        { provide: BookingService, useValue: { getAdminStats: () => of({ per_travel: { 'travel-1': { completed: 4 } } }) } },
        { provide: PaymentService, useValue: { getAdminPaymentStats: () => of({ income_by_manager: { best: 200, reported: 100 } }) } },
        { provide: FeedbackService, useValue: { getAdminStats: () => of({ managers: feedbacks }) } },
      ],
    });

    // Act
    let ranking: ManagerRanking[] = [];
    TestBed.inject(ManagerRankingService).getRanking().subscribe(result => ranking = result);

    // Assert: 40 + 30 + 20 = 90, and 20 + 15 + 0 - 10 = 25
    expect(ranking.map(manager => [manager.username, manager.score])).toEqual([['best', 90], ['reported', 25]]);
    expect(ranking[0].travelers).toBe(4);
  });
});
