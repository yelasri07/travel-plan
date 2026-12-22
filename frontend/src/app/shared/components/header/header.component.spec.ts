import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { HeaderComponent } from './header.component';
import { AuthService } from '../../../core/services/auth.service';

describe('HeaderComponent mobile menu', () => {
  // opens the mobile menu for a role and returns the links to the admin dashboard
  function dashboardLinks(role: string): number {
    TestBed.configureTestingModule({
      imports: [HeaderComponent],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { currentUser: () => ({ id: '1', username: 'test', role }) } },
      ],
    });
    const fixture = TestBed.createComponent(HeaderComponent);
    fixture.componentInstance.toggleMobileMenu();
    fixture.detectChanges();
    return fixture.nativeElement.querySelectorAll('[routerLink^="/dashboard"]').length;
  }

  it('should hide the admin links from a traveler', () => {
    expect(dashboardLinks('TRAVELER')).toBe(0);
  });

  it('should hide the admin links from a manager', () => {
    expect(dashboardLinks('TRAVEL_MANAGER')).toBe(0);
  });

  it('should show the admin links to an admin', () => {
    expect(dashboardLinks('ADMIN')).toBeGreaterThan(0);
  });
});
