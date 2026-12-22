import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { EntityNameComponent } from './entity-name.component';
import { TravelService } from '../../../core/services/travel.service';
import { UserService } from '../../../core/services/user.service';

describe('EntityNameComponent', () => {
  // fake services, no real request is sent
  const fakeUserService = { getUser: vi.fn() };
  const fakeTravelService = { getTravel: vi.fn() };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EntityNameComponent],
      providers: [
        { provide: UserService, useValue: fakeUserService },
        { provide: TravelService, useValue: fakeTravelService },
      ],
    }).compileComponents();
  });

  function showName(type: string, id: string): string {
    const fixture = TestBed.createComponent(EntityNameComponent);
    fixture.componentRef.setInput('type', type);
    fixture.componentRef.setInput('id', id);
    fixture.detectChanges();
    return fixture.nativeElement.textContent.trim();
  }

  it('should show the username of a user', () => {
    fakeUserService.getUser.mockReturnValue(of({ username: 'hamza' }));

    expect(showName('USER', 'user-1')).toBe('hamza');
  });

  it('should show the title of a travel', () => {
    fakeTravelService.getTravel.mockReturnValue(of({ title: 'Trip to Rabat' }));

    expect(showName('TRAVEL', 'travel-1')).toBe('Trip to Rabat');
  });

  it('should say that the user is deleted when the API answers 404', () => {
    fakeUserService.getUser.mockReturnValue(throwError(() => ({ status: 404 })));

    expect(showName('MANAGER', 'user-1')).toBe('Deleted user');
  });

  it('should show the id when the name cannot be loaded', () => {
    fakeUserService.getUser.mockReturnValue(throwError(() => ({ status: 503 })));

    expect(showName('USER', 'user-1')).toBe('user-1');
  });
});
