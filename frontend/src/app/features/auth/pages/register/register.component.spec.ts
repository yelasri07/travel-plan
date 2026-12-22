import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { RegisterComponent } from './register.component';
import { AuthService } from '../../../../core/services/auth.service';

describe('RegisterComponent consent', () => {
  const fakeAuthService = { register: vi.fn(), setCurrentUser: vi.fn() };
  const input = { username: 'hamza', email: 'hamza@example.com', password: 'Test@1234', role: 'TRAVELER' as const };

  function createForm() {
    fakeAuthService.register.mockReset();
    fakeAuthService.register.mockReturnValue(of({ id: '1', token: 'token' }));
    TestBed.configureTestingModule({
      imports: [RegisterComponent],
      providers: [
        provideRouter([{ path: 'dashboard', children: [] }]),
        { provide: AuthService, useValue: fakeAuthService },
      ],
    });
    const fixture = TestBed.createComponent(RegisterComponent);
    fixture.componentInstance.registerForm.patchValue(input);
    return fixture;
  }

  it('should not create the account when the box is not checked', () => {
    const fixture = createForm();

    fixture.componentInstance.handleOnSubmit();
    fixture.detectChanges();

    expect(fakeAuthService.register).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('You must accept the privacy policy');
  });

  it('should create the account when the box is checked', () => {
    const fixture = createForm();
    fixture.componentInstance.registerForm.controls.consent.setValue(true);

    fixture.componentInstance.handleOnSubmit();

    expect(fakeAuthService.register).toHaveBeenCalledWith(input);
  });
});
